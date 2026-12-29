package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.PuppyRequest;
import fr.thrx.puphub.dto.PuppyResponse;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.mapper.PuppyMapper;
import fr.thrx.puphub.model.MemberRole;
import fr.thrx.puphub.model.Puppy;
import fr.thrx.puphub.model.PuppyMember;
import fr.thrx.puphub.model.PuppyPhoto;
import fr.thrx.puphub.repository.PuppyMemberRepository;
import fr.thrx.puphub.repository.PuppyPhotoRepository;
import fr.thrx.puphub.repository.PuppyRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
@RequiredArgsConstructor
public class PuppyService {

    private static final List<String> PHOTO_TYPES = List.of("image/jpeg", "image/png", "image/webp");

    private final PuppyMapper puppyMapper;
    private final PuppyRepository puppyRepository;
    private final PuppyPhotoRepository photoRepository;
    private final PuppyMemberRepository memberRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Puppy get(Long puppyId) {
        return puppyRepository.findById(puppyId).orElseThrow(() -> new NotFoundException("Puppy"));
    }

    /** Guard used by every nested resource. */
    @Transactional(readOnly = true)
    public void requireExists(Long puppyId) {
        if (!puppyRepository.existsById(puppyId)) {
            throw new NotFoundException("Puppy");
        }
    }

    /** The puppy of the account, whether it owns it or was invited. */
    @Transactional(readOnly = true)
    public PuppyResponse getByMember(String username) {
        PuppyMember member = memberRepository.findById(username)
                .orElseThrow(() -> new NotFoundException("Puppy"));
        return toResponse(get(member.getPuppyId()), username);
    }

    public PuppyResponse create(String username, PuppyRequest request) {
        if (memberRepository.existsById(username)) {
            throw alreadyHasPuppy();
        }
        Puppy puppy = new Puppy();
        puppyMapper.update(request, puppy);
        puppyRepository.saveAndFlush(puppy);
        if (memberRepository.add(username, puppy.getId(), MemberRole.OWNER, LocalDateTime.now(clock)) == 0) {
            throw alreadyHasPuppy();
        }
        eventPublisher.publishEvent(new PuppyCreatedEvent(puppy.getId()));
        return toResponse(puppy, username);
    }

    public PuppyResponse update(Long puppyId, String username, PuppyRequest request) {
        Puppy puppy = get(puppyId);
        puppyMapper.update(request, puppy);
        return toResponse(puppy, username);
    }

    public void delete(Long puppyId) {
        puppyRepository.delete(get(puppyId));
    }

    public void savePhoto(Long puppyId, MultipartFile file) throws IOException {
        requireExists(puppyId);
        if (file.isEmpty() || !PHOTO_TYPES.contains(file.getContentType())) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Expected a JPEG, PNG or WebP image");
        }
        photoRepository.save(new PuppyPhoto(puppyId, file.getContentType(), file.getBytes()));
    }

    @Transactional(readOnly = true)
    public PuppyPhoto getPhoto(Long puppyId) {
        return photoRepository.findById(puppyId).orElseThrow(() -> new NotFoundException("Photo"));
    }

    public PuppyResponse toResponse(Puppy puppy, String username) {
        MemberRole role = memberRepository.findById(username).map(PuppyMember::getRole).orElse(null);
        Period period = Period.between(puppy.effectiveBirthDate(), LocalDate.now(clock));
        return puppyMapper.toResponse(puppy, puppyMapper.toAge(period), photoRepository.existsById(puppy.getId()), role);
    }

    private static ResponseStatusException alreadyHasPuppy() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "This account already has a puppy");
    }
}
