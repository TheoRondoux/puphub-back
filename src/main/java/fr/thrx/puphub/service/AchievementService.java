package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.AchievementResponse;
import fr.thrx.puphub.dto.AchievementsResponse;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.mapper.AchievementMapper;
import fr.thrx.puphub.model.AchievementCandidate;
import fr.thrx.puphub.model.AchievementCategory;
import fr.thrx.puphub.model.AchievementCode;
import fr.thrx.puphub.model.AchievementKey;
import fr.thrx.puphub.model.AchievementStatus;
import fr.thrx.puphub.model.AchievementUnlock;
import fr.thrx.puphub.model.Command;
import fr.thrx.puphub.model.ExerciseSession;
import fr.thrx.puphub.model.Puppy;
import fr.thrx.puphub.model.ReminderSettings;
import fr.thrx.puphub.model.SolitudeStep;
import fr.thrx.puphub.repository.AchievementUnlockRepository;
import fr.thrx.puphub.repository.CommandRepository;
import fr.thrx.puphub.repository.ExerciseSessionRepository;
import fr.thrx.puphub.repository.NeedRepository;
import fr.thrx.puphub.repository.ReminderSettingsRepository;
import fr.thrx.puphub.repository.SolitudeStepRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class AchievementService {

    private final AchievementMapper achievementMapper;
    private final AchievementUnlockRepository unlockRepository;
    private final NeedRepository needRepository;
    private final CommandRepository commandRepository;
    private final SolitudeStepRepository solitudeStepRepository;
    private final ExerciseSessionRepository sessionRepository;
    private final ReminderSettingsRepository settingsRepository;
    private final PuppyService puppyService;
    private final Clock clock;

    public Cleanliness cleanliness(Long puppyId) {
        ReminderSettings settings = settingsRepository.findById(puppyId)
                .orElseThrow(() -> new NotFoundException("Puppy"));
        return Cleanliness.of(needRepository.findByPuppyIdOrderByOccurredAt(puppyId), LocalDateTime.now(clock),
                settings.getQuietStart(), settings.getQuietEnd());
    }

    /** Stores newly earned achievements and returns the state of all of them. Unlocks are permanent. */
    public AchievementsResponse evaluate(Long puppyId) {
        List<AchievementCandidate> candidates = candidates(puppyService.get(puppyId));
        Map<AchievementKey, AchievementUnlock> unlocks = unlocks(puppyId);
        LocalDate today = LocalDate.now(clock);
        for (AchievementCandidate candidate : candidates) {
            if (candidate.progress() >= 100 && !unlocks.containsKey(candidate.key())) {
                unlockRepository.unlock(puppyId, candidate.code(), candidate.key().reference(), today);
            }
        }
        unlocks = unlocks(puppyId);

        boolean allUnlocked = !candidates.isEmpty()
                && candidates.stream().map(AchievementCandidate::key).allMatch(unlocks::containsKey);
        if (allUnlocked) {
            unlockRepository.unlock(puppyId, AchievementCode.PERFECT_PUPPY, 0L, today);
            unlocks = unlocks(puppyId);
        }

        List<AchievementResponse> achievements = new ArrayList<>();
        for (AchievementCandidate candidate : candidates) {
            achievements.add(toResponse(candidate, unlocks.get(candidate.key())));
        }
        long earned = candidates.stream().map(AchievementCandidate::key).filter(unlocks::containsKey).count();
        int finalProgress = candidates.isEmpty() ? 0 : (int) (earned * 100 / candidates.size());
        AchievementCandidate perfect = new AchievementCandidate(AchievementCode.PERFECT_PUPPY, AchievementCategory.FINAL,
                finalProgress, earned > 0, null, null, null, null);
        achievements.add(toResponse(perfect, unlocks.get(perfect.key())));

        long unlockedCount = achievements.stream().filter(a -> a.status() == AchievementStatus.UNLOCKED).count();
        return achievementMapper.toResponse(unlockedCount, achievements.size(), achievements);
    }

    public void acknowledge(Long puppyId, AchievementCode code, Integer targetMinutes, Long commandId) {
        long reference = AchievementKey.of(code, targetMinutes, commandId).reference();
        unlockRepository.findById(new AchievementUnlock.Key(puppyId, code, reference))
                .orElseThrow(() -> new NotFoundException("Unlocked achievement"))
                .setAcknowledged(true);
    }

    private Map<AchievementKey, AchievementUnlock> unlocks(Long puppyId) {
        return unlockRepository.findByPuppyId(puppyId).stream()
                .collect(Collectors.toMap(AchievementUnlock::key, Function.identity()));
    }

    private List<AchievementCandidate> candidates(Puppy puppy) {
        Long puppyId = puppy.getId();
        Cleanliness cleanliness = cleanliness(puppyId);
        List<ExerciseSession> sessions = sessionRepository.findByPuppyIdOrderByOccurredAtDescIdDesc(puppyId);
        List<AchievementCandidate> candidates = new ArrayList<>();

        candidates.add(streak(AchievementCode.HOUSE_TRAINED_NIGHT, cleanliness.nightStreak(), puppy.getNightStreakGoal()));
        candidates.add(streak(AchievementCode.HOUSE_TRAINED_DAY, cleanliness.dayStreak(), puppy.getDayStreakGoal()));

        int bestAlone = sessions.stream()
                .filter(session -> session.isSuccess() && session.getAloneMinutes() != null)
                .mapToInt(ExerciseSession::getAloneMinutes)
                .max().orElse(0);
        boolean triedAlone = sessions.stream().anyMatch(session -> session.getAloneMinutes() != null);
        Integer previousMinutes = null;
        boolean previousReached = true;
        for (SolitudeStep step : solitudeStepRepository.findByPuppyIdOrderByMinutes(puppyId)) {
            boolean reached = bestAlone >= step.getMinutes();
            int progress = previousReached ? Math.min(100, bestAlone * 100 / step.getMinutes()) : 0;
            candidates.add(new AchievementCandidate(AchievementCode.ALONE, AchievementCategory.SOLITUDE, progress,
                    triedAlone && previousReached, step.getMinutes(), null, null,
                    previousReached ? null : previousMinutes));
            previousMinutes = step.getMinutes();
            previousReached = reached;
        }

        for (Command command : commandRepository.findByPuppyIdAndArchivedFalseOrderById(puppyId)) {
            if (command.isHasAchievement()) {
                int successes = ExerciseRules.recentSuccesses(sessions, command.getId());
                candidates.add(new AchievementCandidate(AchievementCode.COMMAND, AchievementCategory.OBEDIENCE,
                        successes * 100 / ExerciseRules.MASTERY_ATTEMPTS,
                        ExerciseRules.recentAttempts(sessions, command.getId()) > 0, null, command.getId(),
                        command.getName(), null));
            }
        }
        return candidates;
    }

    private AchievementCandidate streak(AchievementCode code, int streak, int goal) {
        return new AchievementCandidate(code, AchievementCategory.CLEANLINESS,
                Math.min(100, streak * 100 / goal), streak > 0, null, null, null, null);
    }

    private AchievementResponse toResponse(AchievementCandidate candidate, AchievementUnlock unlock) {
        if (unlock != null) {
            return achievementMapper.toUnlocked(candidate, unlock);
        }
        AchievementStatus status = candidate.requiredMinutes() != null ? AchievementStatus.LOCKED
                : candidate.started() ? AchievementStatus.IN_PROGRESS : AchievementStatus.NOT_STARTED;
        return achievementMapper.toPending(candidate, status);
    }
}
