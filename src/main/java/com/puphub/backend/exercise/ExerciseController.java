package com.puphub.backend.exercise;

import com.puphub.backend.achievement.AchievementService;
import com.puphub.backend.common.DateRange;
import com.puphub.backend.common.NotFoundException;
import com.puphub.backend.puppy.PuppyService;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}")
@Transactional
@RequiredArgsConstructor
public class ExerciseController {

    private final CommandRepository commandRepository;
    private final SolitudeStepRepository solitudeStepRepository;
    private final ExerciseSessionRepository sessionRepository;
    private final PuppyService puppyService;
    private final AchievementService achievementService;
    private final Clock clock;

    @GetMapping("/commands")
    List<CommandResponse> listCommands(@PathVariable Long puppyId) {
        puppyService.requireExists(puppyId);
        List<ExerciseSession> sessions = sessionRepository.findByPuppyIdOrderByOccurredAtDescIdDesc(puppyId);
        return commandRepository.findByPuppyIdAndArchivedFalseOrderById(puppyId).stream()
                .map(command -> new CommandResponse(command.getId(), command.getName(),
                        ExerciseRules.recentSuccesses(sessions, command.getId()),
                        ExerciseRules.recentAttempts(sessions, command.getId())))
                .toList();
    }

    @PostMapping("/commands")
    @ResponseStatus(HttpStatus.CREATED)
    CommandResponse createCommand(@PathVariable Long puppyId, @Valid @RequestBody CommandRequest request) {
        puppyService.requireExists(puppyId);
        Command command = commandRepository.saveAndFlush(new Command(puppyId, request.name().strip(), true));
        return new CommandResponse(command.getId(), command.getName(), 0, 0);
    }

    @DeleteMapping("/commands/{commandId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteCommand(@PathVariable Long puppyId, @PathVariable Long commandId) {
        findCommand(puppyId, commandId).setArchived(true);
    }

    @GetMapping("/solitude-steps")
    List<SolitudeStepResponse> listSteps(@PathVariable Long puppyId) {
        puppyService.requireExists(puppyId);
        int best = sessionRepository.findByPuppyIdOrderByOccurredAtDescIdDesc(puppyId).stream()
                .filter(session -> session.isSuccess() && session.getAloneMinutes() != null)
                .mapToInt(ExerciseSession::getAloneMinutes)
                .max().orElse(0);
        return solitudeStepRepository.findByPuppyIdOrderByMinutes(puppyId).stream()
                .map(step -> new SolitudeStepResponse(step.getId(), step.getMinutes(), best >= step.getMinutes()))
                .toList();
    }

    @PostMapping("/solitude-steps")
    @ResponseStatus(HttpStatus.CREATED)
    SolitudeStepResponse createStep(@PathVariable Long puppyId, @Valid @RequestBody SolitudeStepRequest request) {
        puppyService.requireExists(puppyId);
        SolitudeStep step = solitudeStepRepository.saveAndFlush(new SolitudeStep(puppyId, request.minutes()));
        return new SolitudeStepResponse(step.getId(), step.getMinutes(), false);
    }

    @DeleteMapping("/solitude-steps/{stepId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteStep(@PathVariable Long puppyId, @PathVariable Long stepId) {
        solitudeStepRepository.delete(solitudeStepRepository.findByIdAndPuppyId(stepId, puppyId)
                .orElseThrow(() -> new NotFoundException("Solitude step")));
    }

    @GetMapping("/exercises")
    List<ExerciseResponse> listSessions(@PathVariable Long puppyId,
                                        @RequestParam(required = false) LocalDate from,
                                        @RequestParam(required = false) LocalDate to) {
        puppyService.requireExists(puppyId);
        DateRange range = DateRange.of(from, to, LocalDate.now(clock));
        // Includes archived commands, whose past sessions still need a name.
        Map<Long, String> names = commandRepository.findAll().stream()
                .filter(command -> command.getPuppyId().equals(puppyId))
                .collect(Collectors.toMap(Command::getId, Command::getName));
        return sessionRepository
                .findByPuppyIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtDesc(
                        puppyId, range.start(), range.endExclusive())
                .stream()
                .map(session -> toResponse(session, names.get(session.getCommandId())))
                .toList();
    }

    @PostMapping("/exercises")
    @ResponseStatus(HttpStatus.CREATED)
    ExerciseResponse createSession(@PathVariable Long puppyId, @Valid @RequestBody ExerciseRequest request) {
        puppyService.requireExists(puppyId);
        String commandName = request.commandId() == null
                ? null
                : findCommand(puppyId, request.commandId()).getName();
        ExerciseSession session = new ExerciseSession();
        session.setPuppyId(puppyId);
        session.setCommandId(request.commandId());
        session.setAloneMinutes(request.aloneMinutes());
        session.setSuccess(request.success());
        session.setOccurredAt(request.occurredAt() != null
                ? request.occurredAt()
                : LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        session.setNote(request.note());
        sessionRepository.save(session);
        achievementService.evaluate(puppyId);
        return toResponse(session, commandName);
    }

    @DeleteMapping("/exercises/{exerciseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSession(@PathVariable Long puppyId, @PathVariable Long exerciseId) {
        sessionRepository.delete(sessionRepository.findByIdAndPuppyId(exerciseId, puppyId)
                .orElseThrow(() -> new NotFoundException("Exercise")));
    }

    private Command findCommand(Long puppyId, Long commandId) {
        return commandRepository.findByIdAndPuppyIdAndArchivedFalse(commandId, puppyId)
                .orElseThrow(() -> new NotFoundException("Command"));
    }

    private ExerciseResponse toResponse(ExerciseSession session, String commandName) {
        return new ExerciseResponse(session.getId(), session.getCommandId(), commandName, session.getAloneMinutes(),
                session.isSuccess(), session.getOccurredAt(), session.getNote());
    }
}
