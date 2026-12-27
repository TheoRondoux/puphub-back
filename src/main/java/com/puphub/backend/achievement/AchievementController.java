package com.puphub.backend.achievement;

import com.puphub.backend.puppy.Puppy;
import com.puphub.backend.puppy.PuppyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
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
@Transactional
@RequiredArgsConstructor
public class AchievementController {

    private final AchievementService achievementService;
    private final PuppyService puppyService;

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
        Puppy puppy = puppyService.get(puppyId);
        return new GoalsBody(puppy.getNightStreakGoal(), puppy.getDayStreakGoal());
    }

    @PutMapping("/goals")
    GoalsBody updateGoals(@PathVariable Long puppyId, @Valid @RequestBody GoalsBody body) {
        Puppy puppy = puppyService.get(puppyId);
        puppy.setNightStreakGoal(body.nightStreakGoal());
        puppy.setDayStreakGoal(body.dayStreakGoal());
        return body;
    }
}
