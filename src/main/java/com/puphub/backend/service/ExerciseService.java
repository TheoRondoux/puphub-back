package com.puphub.backend.service;

import com.puphub.backend.dto.CommandRequest;
import com.puphub.backend.dto.CommandResponse;
import com.puphub.backend.dto.DateRange;
import com.puphub.backend.dto.ExerciseRequest;
import com.puphub.backend.dto.ExerciseResponse;
import com.puphub.backend.dto.SolitudeStepRequest;
import com.puphub.backend.dto.SolitudeStepResponse;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.Command;
import com.puphub.backend.model.ExerciseSession;
import com.puphub.backend.model.SolitudeStep;
import com.puphub.backend.repository.CommandRepository;
import com.puphub.backend.repository.ExerciseSessionRepository;
import com.puphub.backend.repository.SolitudeStepRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ExerciseService {

    private final CommandRepository commandRepository;
    private final SolitudeStepRepository solitudeStepRepository;
    private final ExerciseSessionRepository sessionRepository;
    private final PuppyService puppyService;
    private final AchievementService achievementService;
    private final Clock clock;

    public List<CommandResponse> listCommands(Long puppyId) {
        puppyService.requireExists(puppyId);
        List<ExerciseSession> sessions = sessionRepository.findByPuppyIdOrderByOccurredAtDescIdDesc(puppyId);
        return commandRepository.findByPuppyIdAndArchivedFalseOrderById(puppyId).stream()
                .map(command -> new CommandResponse(command.getId(), command.getName(),
                        ExerciseRules.recentSuccesses(sessions, command.getId()),
                        ExerciseRules.recentAttempts(sessions, command.getId())))
                .toList();
    }

    public CommandResponse createCommand(Long puppyId, CommandRequest request) {
        puppyService.requireExists(puppyId);
        Command command = commandRepository.saveAndFlush(new Command(puppyId, request.name().strip(), true));
        return new CommandResponse(command.getId(), command.getName(), 0, 0);
    }

    public void deleteCommand(Long puppyId, Long commandId) {
        findCommand(puppyId, commandId).setArchived(true);
    }

    public List<SolitudeStepResponse> listSteps(Long puppyId) {
        puppyService.requireExists(puppyId);
        int best = sessionRepository.findByPuppyIdOrderByOccurredAtDescIdDesc(puppyId).stream()
                .filter(session -> session.isSuccess() && session.getAloneMinutes() != null)
                .mapToInt(ExerciseSession::getAloneMinutes)
                .max().orElse(0);
        return solitudeStepRepository.findByPuppyIdOrderByMinutes(puppyId).stream()
                .map(step -> new SolitudeStepResponse(step.getId(), step.getMinutes(), best >= step.getMinutes()))
                .toList();
    }

    public SolitudeStepResponse createStep(Long puppyId, SolitudeStepRequest request) {
        puppyService.requireExists(puppyId);
        SolitudeStep step = solitudeStepRepository.saveAndFlush(new SolitudeStep(puppyId, request.minutes()));
        return new SolitudeStepResponse(step.getId(), step.getMinutes(), false);
    }

    public void deleteStep(Long puppyId, Long stepId) {
        solitudeStepRepository.delete(solitudeStepRepository.findByIdAndPuppyId(stepId, puppyId)
                .orElseThrow(() -> new NotFoundException("Solitude step")));
    }

    public List<ExerciseResponse> listSessions(Long puppyId, LocalDate from, LocalDate to) {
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

    public ExerciseResponse createSession(Long puppyId, ExerciseRequest request) {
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

    public void deleteSession(Long puppyId, Long exerciseId) {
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
