package fr.thrx.puphub.controller;

import fr.thrx.puphub.config.AuthenticationInterceptor;
import fr.thrx.puphub.dto.ExerciseRequest;
import fr.thrx.puphub.dto.ExerciseResponse;
import fr.thrx.puphub.service.ExerciseService;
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
@RequestMapping("/api/v1/puppies/{puppyId}/exercises")
@RequiredArgsConstructor
public class ExerciseController {

    private final ExerciseService exerciseService;

    @GetMapping
    List<ExerciseResponse> list(@PathVariable Long puppyId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return exerciseService.list(puppyId, from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ExerciseResponse create(@PathVariable Long puppyId,
            @RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
            @Valid @RequestBody ExerciseRequest request) {
        return exerciseService.create(puppyId, username, request);
    }

    @PutMapping("/{exerciseId}")
    ExerciseResponse update(@PathVariable Long puppyId, @PathVariable Long exerciseId,
            @Valid @RequestBody ExerciseRequest request) {
        return exerciseService.update(puppyId, exerciseId, request);
    }

    @DeleteMapping("/{exerciseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long exerciseId) {
        exerciseService.delete(puppyId, exerciseId);
    }
}
