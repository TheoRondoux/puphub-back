package com.puphub.backend.controller;

import com.puphub.backend.dto.CommandRequest;
import com.puphub.backend.dto.CommandResponse;
import com.puphub.backend.dto.ExerciseRequest;
import com.puphub.backend.dto.ExerciseResponse;
import com.puphub.backend.dto.SolitudeStepRequest;
import com.puphub.backend.dto.SolitudeStepResponse;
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
@RequestMapping("/api/v1/puppies/{puppyId}")
@RequiredArgsConstructor
public class ExerciseController {

    private final ExerciseService exerciseService;

    @GetMapping("/commands")
    List<CommandResponse> listCommands(@PathVariable Long puppyId) {
        return exerciseService.listCommands(puppyId);
    }

    @PostMapping("/commands")
    @ResponseStatus(HttpStatus.CREATED)
    CommandResponse createCommand(@PathVariable Long puppyId, @Valid @RequestBody CommandRequest request) {
        return exerciseService.createCommand(puppyId, request);
    }

    @DeleteMapping("/commands/{commandId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteCommand(@PathVariable Long puppyId, @PathVariable Long commandId) {
        exerciseService.deleteCommand(puppyId, commandId);
    }

    @GetMapping("/solitude-steps")
    List<SolitudeStepResponse> listSteps(@PathVariable Long puppyId) {
        return exerciseService.listSteps(puppyId);
    }

    @PostMapping("/solitude-steps")
    @ResponseStatus(HttpStatus.CREATED)
    SolitudeStepResponse createStep(@PathVariable Long puppyId, @Valid @RequestBody SolitudeStepRequest request) {
        return exerciseService.createStep(puppyId, request);
    }

    @DeleteMapping("/solitude-steps/{stepId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteStep(@PathVariable Long puppyId, @PathVariable Long stepId) {
        exerciseService.deleteStep(puppyId, stepId);
    }

    @GetMapping("/exercises")
    List<ExerciseResponse> listSessions(@PathVariable Long puppyId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return exerciseService.listSessions(puppyId, from, to);
    }

    @PostMapping("/exercises")
    @ResponseStatus(HttpStatus.CREATED)
    ExerciseResponse createSession(@PathVariable Long puppyId, @Valid @RequestBody ExerciseRequest request) {
        return exerciseService.createSession(puppyId, request);
    }

    @DeleteMapping("/exercises/{exerciseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSession(@PathVariable Long puppyId, @PathVariable Long exerciseId) {
        exerciseService.deleteSession(puppyId, exerciseId);
    }
}
