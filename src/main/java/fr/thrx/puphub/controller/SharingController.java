package fr.thrx.puphub.controller;

import fr.thrx.puphub.config.AuthenticationInterceptor;
import fr.thrx.puphub.dto.AcceptInvitationRequest;
import fr.thrx.puphub.dto.InvitationResponse;
import fr.thrx.puphub.dto.MemberResponse;
import fr.thrx.puphub.dto.PuppyResponse;
import fr.thrx.puphub.service.SharingService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SharingController {

    private final SharingService sharingService;

    @PostMapping("/puppies/{puppyId}/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    InvitationResponse invite(@PathVariable Long puppyId,
            @RequestAttribute(AuthenticationInterceptor.USERNAME) String username) {
        return sharingService.invite(puppyId, username);
    }

    @PostMapping("/invitations/accept")
    PuppyResponse accept(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
            @Valid @RequestBody AcceptInvitationRequest request) {
        return sharingService.accept(username, request.code());
    }

    @GetMapping("/puppies/{puppyId}/members")
    List<MemberResponse> members(@PathVariable Long puppyId) {
        return sharingService.members(puppyId);
    }

    @DeleteMapping("/puppies/{puppyId}/members/{member}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable Long puppyId, @PathVariable String member,
            @RequestAttribute(AuthenticationInterceptor.USERNAME) String username) {
        sharingService.remove(puppyId, username, member);
    }
}
