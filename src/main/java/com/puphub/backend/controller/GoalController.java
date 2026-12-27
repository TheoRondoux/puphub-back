package com.puphub.backend.controller;

import com.puphub.backend.dto.GoalsBody;
import com.puphub.backend.service.GoalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/goals")
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    GoalsBody get(@PathVariable Long puppyId) {
        return goalService.get(puppyId);
    }

    @PutMapping
    GoalsBody update(@PathVariable Long puppyId, @Valid @RequestBody GoalsBody body) {
        return goalService.update(puppyId, body);
    }
}
