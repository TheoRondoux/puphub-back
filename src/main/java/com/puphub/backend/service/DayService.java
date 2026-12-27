package com.puphub.backend.service;

import com.puphub.backend.dto.DayResponse;
import com.puphub.backend.dto.DayStepRequest;
import com.puphub.backend.dto.DayStepResponse;
import com.puphub.backend.dto.ReminderSettingsBody;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.DayStep;
import com.puphub.backend.model.ReminderSettings;
import com.puphub.backend.model.StepCategory;
import com.puphub.backend.model.StepStatus;
import com.puphub.backend.repository.DayStepRepository;
import com.puphub.backend.repository.ReminderSettingsRepository;
import com.puphub.backend.repository.SolitudeStepRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class DayService {

    private static final Duration WALK_MATCH_WINDOW = Duration.ofMinutes(90);

    private final DayStepRepository stepRepository;
    private final ReminderSettingsRepository settingsRepository;
    private final SolitudeStepRepository solitudeStepRepository;
    private final PuppyService puppyService;
    private final Clock clock;

    @EventListener
    void onPuppyCreated(PuppyCreatedEvent event) {
        ReminderSettings settings = new ReminderSettings();
        settings.setPuppyId(event.puppyId());
        settings.getWalkTimes().addAll(List.of(LocalTime.of(8, 0), LocalTime.of(12, 30), LocalTime.of(14, 20),
                LocalTime.of(17, 0), LocalTime.of(21, 0)));
        settings.getMealTimes().addAll(List.of(LocalTime.of(7, 30), LocalTime.of(12, 0), LocalTime.of(18, 30)));
        settingsRepository.save(settings);
    }

    public DayResponse getDay(Long puppyId, LocalDate date) {
        puppyService.requireExists(puppyId);
        planIfNeeded(puppyId, date);
        List<DayStepResponse> steps = stepRepository.findByPuppyIdAndDateOrderByPlannedTimeAscIdAsc(puppyId, date)
                .stream().map(DayStepResponse::from).toList();
        long done = steps.stream().filter(step -> step.status() == StepStatus.DONE).count();
        return new DayResponse(date, done, steps.size(), steps);
    }

    public DayStepResponse addStep(Long puppyId, LocalDate date, DayStepRequest request) {
        puppyService.requireExists(puppyId);
        planIfNeeded(puppyId, date);
        DayStep step = new DayStep();
        step.setPuppyId(puppyId);
        step.setDate(date);
        apply(step, request);
        return DayStepResponse.from(stepRepository.save(step));
    }

    public DayStepResponse updateStep(Long puppyId, Long stepId, DayStepRequest request) {
        DayStep step = find(puppyId, stepId);
        apply(step, request);
        return DayStepResponse.from(step);
    }

    public void deleteStep(Long puppyId, Long stepId) {
        stepRepository.delete(find(puppyId, stepId));
    }

    /** Ticks the closest pending walk step when a walk is recorded. */
    public void completeWalkStep(Long puppyId, LocalDateTime startedAt, String location) {
        planIfNeeded(puppyId, startedAt.toLocalDate());
        LocalTime time = startedAt.toLocalTime();
        stepRepository.findByPuppyIdAndDateOrderByPlannedTimeAscIdAsc(puppyId, startedAt.toLocalDate()).stream()
                .filter(step -> step.getCategory() == StepCategory.WALK && step.getStatus() == StepStatus.TODO)
                .filter(step -> distance(step, time).compareTo(WALK_MATCH_WINDOW) <= 0)
                .min(Comparator.comparing(step -> distance(step, time)))
                .ifPresent(step -> {
                    step.setStatus(StepStatus.DONE);
                    step.setActualTime(time.truncatedTo(ChronoUnit.MINUTES));
                    if (step.getLocation() == null) {
                        step.setLocation(location);
                    }
                });
    }

    @Transactional(readOnly = true)
    public ReminderSettingsBody getSettings(Long puppyId) {
        return ReminderSettingsBody.from(findSettings(puppyId));
    }

    /** Saves the settings and rebuilds the untouched steps of the days not yet over. */
    public ReminderSettingsBody updateSettings(Long puppyId, ReminderSettingsBody body) {
        ReminderSettings settings = findSettings(puppyId);
        settings.getWalkTimes().clear();
        settings.getWalkTimes().addAll(body.walkTimes());
        settings.getMealTimes().clear();
        settings.getMealTimes().addAll(body.mealTimes());
        settings.setWalkReminderEnabled(body.walkReminderEnabled());
        settings.setWalkReminderMinutesBefore(body.walkReminderMinutesBefore());
        settings.setMealReminderEnabled(body.mealReminderEnabled());
        settings.setSolitudeReminderEnabled(body.solitudeReminderEnabled());
        settings.setSolitudeTime(body.solitudeTime());
        settings.setQuietHoursEnabled(body.quietHoursEnabled());
        settings.setQuietStart(body.quietStart());
        settings.setQuietEnd(body.quietEnd());

        LocalDate today = LocalDate.now(clock);
        for (LocalDate date : stepRepository.findPlannedDays(puppyId, today)) {
            List<DayStep> existing = stepRepository.findByPuppyIdAndDateOrderByPlannedTimeAscIdAsc(puppyId, date);
            List<DayStep> untouched = existing.stream()
                    .filter(step -> step.isGenerated() && step.getStatus() == StepStatus.TODO)
                    .toList();
            stepRepository.deleteAll(untouched);
            List<DayStep> kept = new ArrayList<>(existing);
            kept.removeAll(untouched);
            stepRepository.saveAll(buildSteps(settings, date).stream()
                    .filter(candidate -> kept.stream().noneMatch(step -> step.isGenerated()
                            && step.getCategory() == candidate.getCategory()
                            && step.getPlannedTime().equals(candidate.getPlannedTime())))
                    .toList());
        }
        return ReminderSettingsBody.from(settings);
    }

    private void planIfNeeded(Long puppyId, LocalDate date) {
        // Past days are never filled in after the fact.
        if (date.isBefore(LocalDate.now(clock)) || stepRepository.claimDay(puppyId, date) == 0) {
            return;
        }
        stepRepository.saveAll(buildSteps(findSettings(puppyId), date));
    }

    private List<DayStep> buildSteps(ReminderSettings settings, LocalDate date) {
        Long puppyId = settings.getPuppyId();
        List<DayStep> steps = new ArrayList<>();
        for (LocalTime time : settings.getMealTimes()) {
            String title = time.getHour() < 11 ? "Petit-déjeuner"
                    : time.getHour() < 15 ? "Repas du midi" : "Repas du soir";
            steps.add(newStep(puppyId, date, title, StepCategory.MEAL, time));
        }
        TreeSet<LocalTime> walkTimes = new TreeSet<>(settings.getWalkTimes());
        for (LocalTime time : walkTimes) {
            String title = time.equals(walkTimes.first()) ? "Sortie du matin"
                    : time.equals(walkTimes.last()) ? "Dernière sortie" : "Sortie";
            steps.add(newStep(puppyId, date, title, StepCategory.WALK, time));
        }
        solitudeStepRepository.findByPuppyIdOrderByMinutes(puppyId).stream().findFirst()
                .ifPresent(first -> steps.add(newStep(puppyId, date, "Séance de solitude",
                        StepCategory.SOLITUDE, settings.getSolitudeTime())));
        return steps;
    }

    private DayStep newStep(Long puppyId, LocalDate date, String title, StepCategory category, LocalTime time) {
        DayStep step = new DayStep();
        step.setPuppyId(puppyId);
        step.setDate(date);
        step.setTitle(title);
        step.setCategory(category);
        step.setPlannedTime(time);
        step.setGenerated(true);
        return step;
    }

    private static Duration distance(DayStep step, LocalTime time) {
        return Duration.between(step.getPlannedTime(), time).abs();
    }

    private DayStep find(Long puppyId, Long stepId) {
        return stepRepository.findByIdAndPuppyId(stepId, puppyId).orElseThrow(() -> new NotFoundException("Step"));
    }

    private ReminderSettings findSettings(Long puppyId) {
        return settingsRepository.findById(puppyId).orElseThrow(() -> new NotFoundException("Puppy"));
    }

    private void apply(DayStep step, DayStepRequest request) {
        step.setTitle(request.title().strip());
        step.setCategory(request.category());
        step.setStatus(request.status());
        step.setPlannedTime(request.plannedTime());
        step.setActualTime(request.actualTime());
        step.setLocation(request.location());
        step.setNote(request.note());
    }
}
