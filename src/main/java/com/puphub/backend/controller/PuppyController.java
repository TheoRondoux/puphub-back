package com.puphub.backend.controller;

import com.puphub.backend.config.AuthenticationInterceptor;
import com.puphub.backend.dto.PuppyRequest;
import com.puphub.backend.dto.PuppyResponse;
import com.puphub.backend.service.PuppyService;
import jakarta.validation.Valid;
import java.util.List;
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

    @GetMapping
    List<PuppyResponse> list(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username) {
        return puppyService.list(username);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PuppyResponse create(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
                         @Valid @RequestBody PuppyRequest request) {
        return puppyService.create(username, request);
    }

    @GetMapping("/{puppyId}")
    PuppyResponse get(@PathVariable Long puppyId) {
        return puppyService.toResponse(puppyService.get(puppyId));
    }

    @PutMapping("/{puppyId}")
    PuppyResponse update(@PathVariable Long puppyId, @Valid @RequestBody PuppyRequest request) {
        return puppyService.update(puppyId, request);
    }

    @DeleteMapping("/{puppyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId) {
        puppyService.delete(puppyId);
    }
}
