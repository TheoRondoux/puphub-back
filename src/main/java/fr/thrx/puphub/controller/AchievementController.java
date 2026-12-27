package fr.thrx.puphub.controller;

import fr.thrx.puphub.dto.AchievementsResponse;
import fr.thrx.puphub.model.AchievementCode;
import fr.thrx.puphub.service.AchievementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/achievements")
@RequiredArgsConstructor
public class AchievementController {

    private final AchievementService achievementService;

    @GetMapping
    AchievementsResponse list(@PathVariable Long puppyId) {
        return achievementService.evaluate(puppyId);
    }

    @PostMapping("/{code}/acknowledge")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void acknowledge(@PathVariable Long puppyId, @PathVariable AchievementCode code,
            @RequestParam(required = false) Integer targetMinutes,
            @RequestParam(required = false) Long commandId) {
        achievementService.acknowledge(puppyId, code, targetMinutes, commandId);
    }
}
