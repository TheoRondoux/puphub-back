package com.puphub.backend.controller;

import com.puphub.backend.dto.AchievementsResponse;
import com.puphub.backend.dto.GoalsBody;
import com.puphub.backend.service.AchievementService;
import com.puphub.backend.service.GoalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}")
@RequiredArgsConstructor
public class AchievementController {

    private final AchievementService achievementService;
    private final GoalService goalService;

    @GetMapping("/achievements")
    AchievementsResponse list(@PathVariable Long puppyId) {
        return achievementService.evaluate(puppyId);
    }

    @PostMapping("/achievements/{code}/acknowledge")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void acknowledge(@PathVariable Long puppyId, @PathVariable String code) {
        achievementService.acknowledge(puppyId, code);
    }

    @GetMapping("/goals")
    GoalsBody getGoals(@PathVariable Long puppyId) {
        return goalService.get(puppyId);
    }

    @PutMapping("/goals")
    GoalsBody updateGoals(@PathVariable Long puppyId, @Valid @RequestBody GoalsBody body) {
        return goalService.update(puppyId, body);
    }
}
