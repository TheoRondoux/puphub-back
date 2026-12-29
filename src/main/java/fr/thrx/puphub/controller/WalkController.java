package fr.thrx.puphub.controller;

import fr.thrx.puphub.config.AuthenticationInterceptor;
import fr.thrx.puphub.dto.WalkRequest;
import fr.thrx.puphub.dto.WalkResponse;
import fr.thrx.puphub.service.WalkService;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/walks")
@RequiredArgsConstructor
public class WalkController {

    private final WalkService walkService;

    @GetMapping
    List<WalkResponse> list(@PathVariable Long puppyId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return walkService.list(puppyId, from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    WalkResponse create(@PathVariable Long puppyId,
            @RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
            @Valid @RequestBody WalkRequest request) {
        return walkService.create(puppyId, username, request);
    }

    @PutMapping("/{walkId}")
    WalkResponse update(@PathVariable Long puppyId, @PathVariable Long walkId,
            @Valid @RequestBody WalkRequest request) {
        return walkService.update(puppyId, walkId, request);
    }

    @DeleteMapping("/{walkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long walkId) {
        walkService.delete(puppyId, walkId);
    }
}
