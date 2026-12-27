package com.puphub.backend.controller;

import com.puphub.backend.dto.DayResponse;
import com.puphub.backend.dto.DayStepRequest;
import com.puphub.backend.dto.DayStepResponse;
import com.puphub.backend.service.DayService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/days")
@RequiredArgsConstructor
public class DayController {

    private final DayService dayService;

    @GetMapping("/{date}")
    DayResponse get(@PathVariable Long puppyId, @PathVariable LocalDate date) {
        return dayService.getDay(puppyId, date);
    }

    @PostMapping("/{date}/steps")
    @ResponseStatus(HttpStatus.CREATED)
    DayStepResponse addStep(@PathVariable Long puppyId, @PathVariable LocalDate date,
            @Valid @RequestBody DayStepRequest request) {
        return dayService.addStep(puppyId, date, request);
    }

    @PutMapping("/steps/{stepId}")
    DayStepResponse updateStep(@PathVariable Long puppyId, @PathVariable Long stepId,
            @Valid @RequestBody DayStepRequest request) {
        return dayService.updateStep(puppyId, stepId, request);
    }

    @DeleteMapping("/steps/{stepId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteStep(@PathVariable Long puppyId, @PathVariable Long stepId) {
        dayService.deleteStep(puppyId, stepId);
    }
}
