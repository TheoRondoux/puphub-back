package fr.thrx.puphub.controller;

import fr.thrx.puphub.config.AuthenticationInterceptor;
import fr.thrx.puphub.dto.NeedRequest;
import fr.thrx.puphub.dto.NeedResponse;
import fr.thrx.puphub.service.NeedService;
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
@RequestMapping("/api/v1/puppies/{puppyId}/needs")
@RequiredArgsConstructor
public class NeedController {

    private final NeedService needService;

    @GetMapping
    List<NeedResponse> list(@PathVariable Long puppyId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return needService.list(puppyId, from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NeedResponse create(@PathVariable Long puppyId,
            @RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
            @Valid @RequestBody NeedRequest request) {
        return needService.create(puppyId, username, request);
    }

    @PutMapping("/{needId}")
    NeedResponse update(@PathVariable Long puppyId, @PathVariable Long needId,
            @Valid @RequestBody NeedRequest request) {
        return needService.update(puppyId, needId, request);
    }

    @DeleteMapping("/{needId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long needId) {
        needService.delete(puppyId, needId);
    }
}
