package com.puphub.backend.controller;

import com.puphub.backend.dto.DayStepRequest;
import com.puphub.backend.dto.DayStepResponse;
import com.puphub.backend.service.DayService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/steps")
@RequiredArgsConstructor
public class DayStepController {

    private final DayService dayService;

    @PutMapping("/{stepId}")
    DayStepResponse update(@PathVariable Long puppyId, @PathVariable Long stepId,
            @Valid @RequestBody DayStepRequest request) {
        return dayService.updateStep(puppyId, stepId, request);
    }

    @DeleteMapping("/{stepId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long stepId) {
        dayService.deleteStep(puppyId, stepId);
    }
}
