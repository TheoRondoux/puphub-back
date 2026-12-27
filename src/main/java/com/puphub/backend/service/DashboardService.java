package com.puphub.backend.service;

import com.puphub.backend.dto.AchievementResponse;
import com.puphub.backend.dto.DashboardResponse;
import com.puphub.backend.dto.DayStepResponse;
import com.puphub.backend.dto.NeedResponse;
import com.puphub.backend.dto.WalkResponse;
import com.puphub.backend.model.AchievementStatus;
import com.puphub.backend.model.Need;
import com.puphub.backend.model.StepStatus;
import com.puphub.backend.model.Walk;
import com.puphub.backend.repository.NeedRepository;
import com.puphub.backend.repository.WalkRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final PuppyService puppyService;
    private final NeedRepository needRepository;
    private final WalkRepository walkRepository;
    private final DayService dayService;
    private final AchievementService achievementService;
    private final Clock clock;

    @Transactional
    public DashboardResponse get(Long puppyId) {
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
