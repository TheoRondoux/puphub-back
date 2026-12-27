package com.puphub.backend.service;

import com.puphub.backend.dto.AchievementResponse;
import com.puphub.backend.dto.AchievementsResponse;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.AchievementCategory;
import com.puphub.backend.model.AchievementStatus;
import com.puphub.backend.model.AchievementUnlock;
import com.puphub.backend.model.Command;
import com.puphub.backend.model.ExerciseSession;
import com.puphub.backend.model.Puppy;
import com.puphub.backend.model.ReminderSettings;
import com.puphub.backend.model.SolitudeStep;
import com.puphub.backend.repository.AchievementUnlockRepository;
import com.puphub.backend.repository.CommandRepository;
import com.puphub.backend.repository.ExerciseSessionRepository;
import com.puphub.backend.repository.NeedRepository;
import com.puphub.backend.repository.ReminderSettingsRepository;
import com.puphub.backend.repository.SolitudeStepRepository;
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
    private record Candidate(String code, AchievementCategory category, String label, int progress,
                             boolean started, String requiredLabel) {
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
        achievements.add(toResponse(new Candidate("PERFECT_PUPPY", AchievementCategory.FINAL, "Chiot parfait",
                finalProgress, earned > 0, null), unlocks.get("PERFECT_PUPPY")));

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

        candidates.add(streak("HOUSE_TRAINED_NIGHT", "Propre la nuit",
                cleanliness.nightStreak(), puppy.getNightStreakGoal()));
        candidates.add(streak("HOUSE_TRAINED_DAY", "Propre le jour",
                cleanliness.dayStreak(), puppy.getDayStreakGoal()));

        int bestAlone = sessions.stream()
                .filter(session -> session.isSuccess() && session.getAloneMinutes() != null)
                .mapToInt(ExerciseSession::getAloneMinutes)
                .max().orElse(0);
        boolean triedAlone = sessions.stream().anyMatch(session -> session.getAloneMinutes() != null);
        String previousLabel = null;
        boolean previousReached = true;
        for (SolitudeStep step : solitudeStepRepository.findByPuppyIdOrderByMinutes(puppyId)) {
            String label = "Seul " + formatDuration(step.getMinutes());
            boolean reached = bestAlone >= step.getMinutes();
            int progress = previousReached ? Math.min(100, bestAlone * 100 / step.getMinutes()) : 0;
            candidates.add(new Candidate("ALONE_" + step.getMinutes(), AchievementCategory.SOLITUDE, label,
                    progress, triedAlone && previousReached, previousReached ? null : previousLabel));
            previousLabel = label;
            previousReached = reached;
        }

        for (Command command : commandRepository.findByPuppyIdAndArchivedFalseOrderById(puppyId)) {
            if (command.isHasAchievement()) {
                int successes = ExerciseRules.recentSuccesses(sessions, command.getId());
                candidates.add(new Candidate("COMMAND_" + command.getId(), AchievementCategory.OBEDIENCE,
                        command.getName(), successes * 100 / ExerciseRules.MASTERY_ATTEMPTS,
                        ExerciseRules.recentAttempts(sessions, command.getId()) > 0, null));
            }
        }
        return candidates;
    }

    private Candidate streak(String code, String label, int streak, int goal) {
        return new Candidate(code, AchievementCategory.CLEANLINESS, label,
                Math.min(100, streak * 100 / goal), streak > 0, null);
    }

    private AchievementResponse toResponse(Candidate candidate, AchievementUnlock unlock) {
        if (unlock != null) {
            return new AchievementResponse(candidate.code(), candidate.category(), candidate.label(),
                    AchievementStatus.UNLOCKED, 100, unlock.getUnlockedOn(), null, unlock.isAcknowledged());
        }
        AchievementStatus status = candidate.requiredLabel() != null ? AchievementStatus.LOCKED
                : candidate.started() ? AchievementStatus.IN_PROGRESS : AchievementStatus.NOT_STARTED;
        return new AchievementResponse(candidate.code(), candidate.category(), candidate.label(),
                status, candidate.progress(), null, candidate.requiredLabel(), false);
    }

    private static String formatDuration(int minutes) {
        if (minutes < 60) {
            return minutes + " min";
        }
        return minutes % 60 == 0 ? minutes / 60 + " h" : minutes / 60 + " h " + minutes % 60;
    }
}
