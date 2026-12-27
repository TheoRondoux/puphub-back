package com.puphub.backend.controller;

import com.puphub.backend.dto.ExerciseRequest;
import com.puphub.backend.dto.ExerciseResponse;
import com.puphub.backend.service.ExerciseService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
        return exerciseService.listSessions(puppyId, from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ExerciseResponse create(@PathVariable Long puppyId, @Valid @RequestBody ExerciseRequest request) {
        return exerciseService.createSession(puppyId, request);
    }

    @DeleteMapping("/{exerciseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long exerciseId) {
        exerciseService.deleteSession(puppyId, exerciseId);
    }
}
