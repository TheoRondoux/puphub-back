package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.InvitationResponse;
import fr.thrx.puphub.dto.MemberResponse;
import fr.thrx.puphub.dto.PuppyResponse;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.model.MemberRole;
import fr.thrx.puphub.model.PuppyInvitation;
import fr.thrx.puphub.model.PuppyMember;
import fr.thrx.puphub.repository.PuppyInvitationRepository;
import fr.thrx.puphub.repository.PuppyMemberRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Who can access a puppy, and how other accounts join it. */
@Service
@Transactional
@RequiredArgsConstructor
public class SharingService {

    private static final Duration INVITATION_LIFETIME = Duration.ofDays(7);
    private static final String CODE_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    /** XXX-XXX, the dash being optional when typed. */
    private static final Pattern TYPED_CODE = Pattern.compile("([A-Z0-9]{3})-?([A-Z0-9]{3})");

    private final PuppyMemberRepository memberRepository;
    private final PuppyInvitationRepository invitationRepository;
    private final PuppyService puppyService;
    private final InvitationAttempts invitationAttempts;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    /** 404 if the puppy does not exist, 403 if the account has no access to it. */
    @Transactional(readOnly = true)
    public PuppyMember requireMember(Long puppyId, String username) {
        puppyService.requireExists(puppyId);
        return memberRepository.findById(username)
                .filter(member -> member.getPuppyId().equals(puppyId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "This puppy belongs to another account"));
    }

    @Transactional(readOnly = true)
    public void requireOwner(Long puppyId, String username) {
        if (requireMember(puppyId, username).getRole() != MemberRole.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can do this");
        }
    }

    /** Replaces any pending code of the puppy. */
    public InvitationResponse invite(Long puppyId, String username) {
        requireOwner(puppyId, username);
        LocalDateTime expiresAt = now().plus(INVITATION_LIFETIME);
        String code = randomCode();
        invitationRepository.save(new PuppyInvitation(puppyId, code, expiresAt));
        return new InvitationResponse(code, expiresAt);
    }

    public PuppyResponse accept(String username, String typedCode) {
        if (memberRepository.existsById(username)) {
            throw alreadyHasPuppy();
        }
        invitationAttempts.register(username);
        var matcher = TYPED_CODE.matcher(typedCode.strip().toUpperCase(Locale.ROOT));
        if (!matcher.matches()) {
            throw new NotFoundException("Invitation");
        }
        String code = matcher.group(1) + "-" + matcher.group(2);
        PuppyInvitation invitation = invitationRepository.findByCode(code)
                .filter(candidate -> candidate.getExpiresAt().isAfter(now()))
                .orElseThrow(() -> new NotFoundException("Invitation"));
        if (invitationRepository.consume(code) == 0) {
            throw new NotFoundException("Invitation");
        }
        if (memberRepository.add(username, invitation.getPuppyId(), MemberRole.MEMBER, now()) == 0) {
            throw alreadyHasPuppy();
        }
        invitationAttempts.reset(username);
        return puppyService.toResponse(puppyService.get(invitation.getPuppyId()), username);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> members(Long puppyId) {
        return memberRepository.findByPuppyIdOrderByJoinedAtAscUsernameAsc(puppyId).stream()
                .map(member -> new MemberResponse(member.getUsername(), member.getRole(), member.getJoinedAt()))
                .toList();
    }

    /** The owner removes anyone else; a member can only leave. */
    public void remove(Long puppyId, String username, String removed) {
        if (!username.equals(removed)) {
            requireOwner(puppyId, username);
        }
        PuppyMember member = memberRepository.findById(removed)
                .filter(candidate -> candidate.getPuppyId().equals(puppyId))
                .orElseThrow(() -> new NotFoundException("Member"));
        if (member.getRole() == MemberRole.OWNER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The owner cannot leave, only delete the puppy");
        }
        memberRepository.delete(member);
    }

    private String randomCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            if (i == 3) {
                code.append('-');
            }
            code.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
        }
        return code.toString();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    private static ResponseStatusException alreadyHasPuppy() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "This account already has a puppy");
    }
}
