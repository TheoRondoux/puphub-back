package com.puphub.backend.controller;

import com.puphub.backend.dto.SolitudeStepRequest;
import com.puphub.backend.dto.SolitudeStepResponse;
import com.puphub.backend.service.ExerciseService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/solitude-steps")
@RequiredArgsConstructor
public class SolitudeStepController {

    private final ExerciseService exerciseService;

    @GetMapping
    List<SolitudeStepResponse> list(@PathVariable Long puppyId) {
        return exerciseService.listSteps(puppyId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SolitudeStepResponse create(@PathVariable Long puppyId, @Valid @RequestBody SolitudeStepRequest request) {
        return exerciseService.createStep(puppyId, request);
    }

    @DeleteMapping("/{stepId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long stepId) {
        exerciseService.deleteStep(puppyId, stepId);
    }
}
