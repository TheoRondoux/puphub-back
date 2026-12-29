package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.DateRange;
import fr.thrx.puphub.dto.ExerciseRequest;
import fr.thrx.puphub.dto.ExerciseResponse;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.mapper.ExerciseMapper;
import fr.thrx.puphub.model.Command;
import fr.thrx.puphub.model.ExerciseSession;
import fr.thrx.puphub.repository.CommandRepository;
import fr.thrx.puphub.repository.ExerciseSessionRepository;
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

    private final ExerciseMapper exerciseMapper;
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
                .map(session -> exerciseMapper.toResponse(session, names.get(session.getCommandId())))
                .toList();
    }

    public ExerciseResponse create(Long puppyId, String username, ExerciseRequest request) {
        puppyService.requireExists(puppyId);
        String commandName = request.commandId() == null
                ? null
                : commandService.get(puppyId, request.commandId()).getName();
        ExerciseSession session = exerciseMapper.toSession(request, puppyId);
        session.setCreatedBy(username);
        if (session.getOccurredAt() == null) {
            session.setOccurredAt(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        }
        sessionRepository.save(session);
        achievementService.evaluate(puppyId);
        return exerciseMapper.toResponse(session, commandName);
    }

    public ExerciseResponse update(Long puppyId, Long exerciseId, ExerciseRequest request) {
        ExerciseSession session = find(puppyId, exerciseId);
        String commandName = null;
        if (request.commandId() != null) {
            // A session may keep its command after it was archived, but cannot move to an archived one.
            Command command = request.commandId().equals(session.getCommandId())
                    ? commandRepository.getReferenceById(request.commandId())
                    : commandService.get(puppyId, request.commandId());
            commandName = command.getName();
        }
        exerciseMapper.update(request, session);
        achievementService.evaluate(puppyId);
        return exerciseMapper.toResponse(session, commandName);
    }

    public void delete(Long puppyId, Long exerciseId) {
        sessionRepository.delete(find(puppyId, exerciseId));
    }

    private ExerciseSession find(Long puppyId, Long exerciseId) {
        return sessionRepository.findByIdAndPuppyId(exerciseId, puppyId)
                .orElseThrow(() -> new NotFoundException("Exercise"));
    }
}
