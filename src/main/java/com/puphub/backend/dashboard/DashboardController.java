package com.puphub.backend.dashboard;

import com.puphub.backend.achievement.AchievementResponse;
import com.puphub.backend.achievement.AchievementService;
import com.puphub.backend.achievement.AchievementStatus;
import com.puphub.backend.need.Need;
import com.puphub.backend.need.NeedRepository;
import com.puphub.backend.need.NeedResponse;
import com.puphub.backend.puppy.PuppyService;
import com.puphub.backend.routine.DayService;
import com.puphub.backend.routine.DayStepResponse;
import com.puphub.backend.routine.StepStatus;
import com.puphub.backend.walk.Walk;
import com.puphub.backend.walk.WalkRepository;
import com.puphub.backend.walk.WalkResponse;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class DashboardController {

    private final PuppyService puppyService;
    private final NeedRepository needRepository;
    private final WalkRepository walkRepository;
    private final DayService dayService;
    private final AchievementService achievementService;
    private final Clock clock;

    @Transactional
    @GetMapping("/api/v1/puppies/{puppyId}/dashboard")
    DashboardResponse get(@PathVariable Long puppyId) {
        var puppy = puppyService.toResponse(puppyService.get(puppyId));
        LocalDate today = LocalDate.now(clock);
        LocalTime now = LocalTime.now(clock).truncatedTo(ChronoUnit.MINUTES);

        List<Need> todayNeeds = needRepository
                .findByPuppyIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtDesc(
                        puppyId, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
        List<Walk> weekWalks = walkRepository
                .findByPuppyIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
                        puppyId, today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay(),
                        today.plusDays(1).atStartOfDay());
        List<DayStepResponse> upcoming = dayService.getDay(puppyId, today).steps().stream()
                .filter(step -> step.status() == StepStatus.TODO && !step.plannedTime().isBefore(now))
                .limit(4)
                .toList();

        List<AchievementResponse> achievements = achievementService.evaluate(puppyId).achievements();
        List<AchievementResponse> solitude = achievements.stream()
                .filter(achievement -> achievement.code().startsWith("ALONE_"))
                .toList();
        Integer reached = solitude.stream()
                .filter(achievement -> achievement.status() == AchievementStatus.UNLOCKED)
                .map(this::minutesOf)
                .reduce((first, second) -> second).orElse(null);
        Integer next = solitude.stream()
                .filter(achievement -> achievement.status() != AchievementStatus.UNLOCKED)
                .map(this::minutesOf)
                .findFirst().orElse(null);

        return new DashboardResponse(
                today,
                puppy,
                new DashboardResponse.Cleanliness(
                        todayNeeds.stream().filter(Need::isOutdoor).count(),
                        todayNeeds.size(),
                        achievementService.cleanliness(puppyId).dryNightsLastWeek()),
                new DashboardResponse.Walks(
                        (int) weekWalks.stream().filter(walk -> walk.getStartedAt().toLocalDate().equals(today)).count(),
                        weekWalks.size(),
                        weekWalks.stream().mapToInt(Walk::getDurationMinutes).sum()),
                new DashboardResponse.Solitude(reached, next),
                upcoming,
                needRepository.findTop3ByPuppyIdOrderByOccurredAtDesc(puppyId).stream()
                        .map(NeedResponse::from).toList(),
                walkRepository.findFirstByPuppyIdOrderByStartedAtDesc(puppyId).map(WalkResponse::from).orElse(null),
                achievements,
                achievements.stream()
                        .filter(achievement -> achievement.status() == AchievementStatus.UNLOCKED
                                && !achievement.acknowledged())
                        .toList());
    }

    private Integer minutesOf(AchievementResponse achievement) {
        return Integer.valueOf(achievement.code().substring("ALONE_".length()));
    }
}
