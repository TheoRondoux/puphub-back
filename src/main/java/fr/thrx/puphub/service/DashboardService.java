package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.AchievementResponse;
import fr.thrx.puphub.dto.DashboardResponse;
import fr.thrx.puphub.dto.DayStepResponse;
import fr.thrx.puphub.dto.NeedResponse;
import fr.thrx.puphub.dto.WalkResponse;
import fr.thrx.puphub.mapper.DashboardMapper;
import fr.thrx.puphub.mapper.NeedMapper;
import fr.thrx.puphub.mapper.WalkMapper;
import fr.thrx.puphub.model.AchievementCategory;
import fr.thrx.puphub.model.AchievementStatus;
import fr.thrx.puphub.model.Need;
import fr.thrx.puphub.model.StepStatus;
import fr.thrx.puphub.model.Walk;
import fr.thrx.puphub.repository.NeedRepository;
import fr.thrx.puphub.repository.WalkRepository;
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

    private final DashboardMapper dashboardMapper;
    private final WalkMapper walkMapper;
    private final NeedMapper needMapper;
    private final PuppyService puppyService;
    private final NeedRepository needRepository;
    private final WalkRepository walkRepository;
    private final DayService dayService;
    private final AchievementService achievementService;
    private final Clock clock;

    @Transactional
    public DashboardResponse get(Long puppyId, String username) {
        var puppy = puppyService.toResponse(puppyService.get(puppyId), username);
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
                .filter(achievement -> achievement.category() == AchievementCategory.SOLITUDE)
                .toList();
        Integer reached = solitude.stream()
                .filter(achievement -> achievement.status() == AchievementStatus.UNLOCKED)
                .map(AchievementResponse::targetMinutes)
                .reduce((first, second) -> second).orElse(null);
        Integer next = solitude.stream()
                .filter(achievement -> achievement.status() != AchievementStatus.UNLOCKED)
                .map(AchievementResponse::targetMinutes)
                .findFirst().orElse(null);

        return dashboardMapper.toResponse(
                today,
                puppy,
                dashboardMapper.toCleanliness(
                        todayNeeds.stream().filter(Need::isOutdoor).count(),
                        todayNeeds.size(),
                        achievementService.cleanliness(puppyId).dryNightsLastWeek()),
                dashboardMapper.toWalks(
                        (int) weekWalks.stream().filter(walk -> walk.getStartedAt().toLocalDate().equals(today)).count(),
                        weekWalks.size(),
                        weekWalks.stream().mapToInt(Walk::getDurationMinutes).sum()),
                dashboardMapper.toSolitude(reached, next),
                upcoming,
                needRepository.findTop3ByPuppyIdOrderByOccurredAtDesc(puppyId).stream()
                        .map(needMapper::toResponse).toList(),
                walkRepository.findFirstByPuppyIdOrderByStartedAtDesc(puppyId).map(walkMapper::toResponse).orElse(null),
                achievements,
                achievements.stream()
                        .filter(achievement -> achievement.status() == AchievementStatus.UNLOCKED
                                && !achievement.acknowledged())
                        .toList());
    }
}
