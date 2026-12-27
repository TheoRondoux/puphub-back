package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.DayResponse;
import fr.thrx.puphub.dto.DayStepRequest;
import fr.thrx.puphub.dto.DayStepResponse;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.model.DayPlan;
import fr.thrx.puphub.model.DayStep;
import fr.thrx.puphub.model.ReminderSettings;
import fr.thrx.puphub.model.StepCategory;
import fr.thrx.puphub.model.StepStatus;
import fr.thrx.puphub.model.StepTitleCode;
import fr.thrx.puphub.repository.DayPlanRepository;
import fr.thrx.puphub.repository.DayStepRepository;
import fr.thrx.puphub.repository.ReminderSettingsRepository;
import fr.thrx.puphub.repository.SolitudeStepRepository;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class DayService {

    private static final Duration WALK_MATCH_WINDOW = Duration.ofMinutes(90);

    private final DayStepRepository stepRepository;
    private final DayPlanRepository dayPlanRepository;
    private final ReminderSettingsRepository settingsRepository;
    private final SolitudeStepRepository solitudeStepRepository;
    private final PuppyService puppyService;
    private final Clock clock;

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

    /** Rebuilds the untouched generated steps of the days not yet over, after the settings changed. */
    public void rebuildUpcomingDays(ReminderSettings settings) {
        Long puppyId = settings.getPuppyId();
        LocalDate today = LocalDate.now(clock);
        for (LocalDate date : plannedDays(puppyId, today)) {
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
    }

    private List<LocalDate> plannedDays(Long puppyId, LocalDate from) {
        return dayPlanRepository.findByPuppyIdAndDayGreaterThanEqual(puppyId, from).stream()
                .map(DayPlan::getDay)
                .toList();
    }

    private void planIfNeeded(Long puppyId, LocalDate date) {
        // Past days are never filled in after the fact.
        if (date.isBefore(LocalDate.now(clock)) || dayPlanRepository.claim(puppyId, date) == 0) {
            return;
        }
        stepRepository.saveAll(buildSteps(findSettings(puppyId), date));
    }

    private List<DayStep> buildSteps(ReminderSettings settings, LocalDate date) {
        Long puppyId = settings.getPuppyId();
        List<DayStep> steps = new ArrayList<>();
        for (LocalTime time : settings.getMealTimes()) {
            StepTitleCode title = time.getHour() < 11 ? StepTitleCode.BREAKFAST
                    : time.getHour() < 15 ? StepTitleCode.LUNCH : StepTitleCode.DINNER;
            steps.add(newStep(puppyId, date, title, StepCategory.MEAL, time));
        }
        TreeSet<LocalTime> walkTimes = new TreeSet<>(settings.getWalkTimes());
        for (LocalTime time : walkTimes) {
            StepTitleCode title = time.equals(walkTimes.first()) ? StepTitleCode.MORNING_WALK
                    : time.equals(walkTimes.last()) ? StepTitleCode.LAST_WALK : StepTitleCode.WALK;
            steps.add(newStep(puppyId, date, title, StepCategory.WALK, time));
        }
        solitudeStepRepository.findByPuppyIdOrderByMinutes(puppyId).stream().findFirst()
                .ifPresent(first -> steps.add(newStep(puppyId, date, StepTitleCode.SOLITUDE_SESSION,
                        StepCategory.SOLITUDE, settings.getSolitudeTime())));
        return steps;
    }

    private DayStep newStep(Long puppyId, LocalDate date, StepTitleCode titleCode, StepCategory category, LocalTime time) {
        DayStep step = new DayStep();
        step.setPuppyId(puppyId);
        step.setDate(date);
        step.setTitleCode(titleCode);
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
        step.setTitleCode(request.titleCode());
        step.setTitle(request.title() == null || request.title().isBlank() ? null : request.title().strip());
        step.setCategory(request.category());
        step.setStatus(request.status());
        step.setPlannedTime(request.plannedTime());
        step.setActualTime(request.actualTime());
        step.setLocation(request.location());
        step.setNote(request.note());
    }
}
