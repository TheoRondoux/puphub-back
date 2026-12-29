package fr.thrx.puphub.controller;

import fr.thrx.puphub.config.AuthenticationInterceptor;
import fr.thrx.puphub.dto.PuppyRequest;
import fr.thrx.puphub.dto.PuppyResponse;
import fr.thrx.puphub.service.PuppyService;
import fr.thrx.puphub.service.SharingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies")
@RequiredArgsConstructor
public class PuppyController {

    private final PuppyService puppyService;
    private final SharingService sharingService;

    @GetMapping
    PuppyResponse getOwn(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username) {
        return puppyService.getByMember(username);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PuppyResponse create(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
                         @Valid @RequestBody PuppyRequest request) {
        return puppyService.create(username, request);
    }

    @GetMapping("/{puppyId}")
    PuppyResponse get(@PathVariable Long puppyId,
                      @RequestAttribute(AuthenticationInterceptor.USERNAME) String username) {
        return puppyService.toResponse(puppyService.get(puppyId), username);
    }

    @PutMapping("/{puppyId}")
    PuppyResponse update(@PathVariable Long puppyId,
                         @RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
                         @Valid @RequestBody PuppyRequest request) {
        return puppyService.update(puppyId, username, request);
    }

    @DeleteMapping("/{puppyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId,
                @RequestAttribute(AuthenticationInterceptor.USERNAME) String username) {
        sharingService.requireOwner(puppyId, username);
        puppyService.delete(puppyId);
    }
}
