package com.puphub.backend.service;

import com.puphub.backend.dto.DateRange;
import com.puphub.backend.dto.ExerciseRequest;
import com.puphub.backend.dto.ExerciseResponse;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.Command;
import com.puphub.backend.model.ExerciseSession;
import com.puphub.backend.repository.CommandRepository;
import com.puphub.backend.repository.ExerciseSessionRepository;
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
    private final ExerciseSessionRepository sessionRepository;
    private final PuppyService puppyService;
    private final CommandService commandService;
    private final AchievementService achievementService;
    private final Clock clock;

    public List<ExerciseResponse> list(Long puppyId, LocalDate from, LocalDate to) {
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

    public ExerciseResponse create(Long puppyId, ExerciseRequest request) {
        puppyService.requireExists(puppyId);
        String commandName = request.commandId() == null
                ? null
                : commandService.get(puppyId, request.commandId()).getName();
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

    public void delete(Long puppyId, Long exerciseId) {
        sessionRepository.delete(sessionRepository.findByIdAndPuppyId(exerciseId, puppyId)
                .orElseThrow(() -> new NotFoundException("Exercise")));
    }

    private ExerciseResponse toResponse(ExerciseSession session, String commandName) {
        return new ExerciseResponse(session.getId(), session.getCommandId(), commandName, session.getAloneMinutes(),
                session.isSuccess(), session.getOccurredAt(), session.getNote());
    }
}
