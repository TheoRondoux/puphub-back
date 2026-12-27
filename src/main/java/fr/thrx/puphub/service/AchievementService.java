package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.AchievementResponse;
import fr.thrx.puphub.dto.AchievementsResponse;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.model.AchievementCategory;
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

    private final AchievementUnlockRepository unlockRepository;
    private final NeedRepository needRepository;
    private final CommandRepository commandRepository;
    private final SolitudeStepRepository solitudeStepRepository;
    private final ExerciseSessionRepository sessionRepository;
    private final ReminderSettingsRepository settingsRepository;
    private final PuppyService puppyService;
    private final Clock clock;

    /** An achievement as computed from the recorded data, before looking at stored unlocks. */
    private record Candidate(String code, AchievementCategory category, int progress, boolean started,
                             Integer targetMinutes, String commandName, String requiredCode) {
    }

    public Cleanliness cleanliness(Long puppyId) {
        ReminderSettings settings = settingsRepository.findById(puppyId)
                .orElseThrow(() -> new NotFoundException("Puppy"));
        return Cleanliness.of(needRepository.findByPuppyIdOrderByOccurredAt(puppyId), LocalDateTime.now(clock),
                settings.getQuietStart(), settings.getQuietEnd());
    }

    /** Stores newly earned achievements and returns the state of all of them. Unlocks are permanent. */
    public AchievementsResponse evaluate(Long puppyId) {
        List<Candidate> candidates = candidates(puppyService.get(puppyId));
        Map<String, AchievementUnlock> unlocks = unlocks(puppyId);
        LocalDate today = LocalDate.now(clock);
        for (Candidate candidate : candidates) {
            if (candidate.progress() >= 100 && !unlocks.containsKey(candidate.code())) {
                unlockRepository.unlock(puppyId, candidate.code(), today);
            }
        }
        unlocks = unlocks(puppyId);

        boolean allUnlocked = !candidates.isEmpty()
                && candidates.stream().map(Candidate::code).allMatch(unlocks::containsKey);
        if (allUnlocked) {
            unlockRepository.unlock(puppyId, "PERFECT_PUPPY", today);
            unlocks = unlocks(puppyId);
        }

        List<AchievementResponse> achievements = new ArrayList<>();
        for (Candidate candidate : candidates) {
            achievements.add(toResponse(candidate, unlocks.get(candidate.code())));
        }
        long earned = candidates.stream().map(Candidate::code).filter(unlocks::containsKey).count();
        int finalProgress = candidates.isEmpty() ? 0 : (int) (earned * 100 / candidates.size());
        achievements.add(toResponse(new Candidate("PERFECT_PUPPY", AchievementCategory.FINAL,
                finalProgress, earned > 0, null, null, null), unlocks.get("PERFECT_PUPPY")));

        long unlockedCount = achievements.stream().filter(a -> a.status() == AchievementStatus.UNLOCKED).count();
        return new AchievementsResponse(unlockedCount, achievements.size(), achievements);
    }

    public void acknowledge(Long puppyId, String code) {
        unlockRepository.findById(new AchievementUnlock.Key(puppyId, code))
                .orElseThrow(() -> new NotFoundException("Unlocked achievement"))
                .setAcknowledged(true);
    }

    private Map<String, AchievementUnlock> unlocks(Long puppyId) {
        return unlockRepository.findByPuppyId(puppyId).stream()
                .collect(Collectors.toMap(AchievementUnlock::getCode, Function.identity()));
    }

    private List<Candidate> candidates(Puppy puppy) {
        Long puppyId = puppy.getId();
        Cleanliness cleanliness = cleanliness(puppyId);
        List<ExerciseSession> sessions = sessionRepository.findByPuppyIdOrderByOccurredAtDescIdDesc(puppyId);
        List<Candidate> candidates = new ArrayList<>();

        candidates.add(streak("HOUSE_TRAINED_NIGHT", cleanliness.nightStreak(), puppy.getNightStreakGoal()));
        candidates.add(streak("HOUSE_TRAINED_DAY", cleanliness.dayStreak(), puppy.getDayStreakGoal()));

        int bestAlone = sessions.stream()
                .filter(session -> session.isSuccess() && session.getAloneMinutes() != null)
                .mapToInt(ExerciseSession::getAloneMinutes)
                .max().orElse(0);
        boolean triedAlone = sessions.stream().anyMatch(session -> session.getAloneMinutes() != null);
        String previousCode = null;
        boolean previousReached = true;
        for (SolitudeStep step : solitudeStepRepository.findByPuppyIdOrderByMinutes(puppyId)) {
            String code = "ALONE_" + step.getMinutes();
            boolean reached = bestAlone >= step.getMinutes();
            int progress = previousReached ? Math.min(100, bestAlone * 100 / step.getMinutes()) : 0;
            candidates.add(new Candidate(code, AchievementCategory.SOLITUDE, progress,
                    triedAlone && previousReached, step.getMinutes(), null, previousReached ? null : previousCode));
            previousCode = code;
            previousReached = reached;
        }

        for (Command command : commandRepository.findByPuppyIdAndArchivedFalseOrderById(puppyId)) {
            if (command.isHasAchievement()) {
                int successes = ExerciseRules.recentSuccesses(sessions, command.getId());
                candidates.add(new Candidate("COMMAND_" + command.getId(), AchievementCategory.OBEDIENCE,
                        successes * 100 / ExerciseRules.MASTERY_ATTEMPTS,
                        ExerciseRules.recentAttempts(sessions, command.getId()) > 0, null, command.getName(), null));
            }
        }
        return candidates;
    }

    private Candidate streak(String code, int streak, int goal) {
        return new Candidate(code, AchievementCategory.CLEANLINESS,
                Math.min(100, streak * 100 / goal), streak > 0, null, null, null);
    }

    private AchievementResponse toResponse(Candidate candidate, AchievementUnlock unlock) {
        if (unlock != null) {
            return new AchievementResponse(candidate.code(), candidate.category(),
                    AchievementStatus.UNLOCKED, 100, unlock.getUnlockedOn(), candidate.targetMinutes(),
                    candidate.commandName(), null, unlock.isAcknowledged());
        }
        AchievementStatus status = candidate.requiredCode() != null ? AchievementStatus.LOCKED
                : candidate.started() ? AchievementStatus.IN_PROGRESS : AchievementStatus.NOT_STARTED;
        return new AchievementResponse(candidate.code(), candidate.category(),
                status, candidate.progress(), null, candidate.targetMinutes(), candidate.commandName(),
                candidate.requiredCode(), false);
    }
}
