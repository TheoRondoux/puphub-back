package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.CommandRequest;
import fr.thrx.puphub.dto.CommandResponse;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.mapper.CommandMapper;
import fr.thrx.puphub.model.Command;
import fr.thrx.puphub.model.ExerciseSession;
import fr.thrx.puphub.repository.CommandRepository;
import fr.thrx.puphub.repository.ExerciseSessionRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class CommandService {

    private final CommandMapper commandMapper;
    private final CommandRepository commandRepository;
    private final ExerciseSessionRepository sessionRepository;
    private final PuppyService puppyService;

    public List<CommandResponse> list(Long puppyId) {
        puppyService.requireExists(puppyId);
        List<ExerciseSession> sessions = sessionRepository.findByPuppyIdOrderByOccurredAtDescIdDesc(puppyId);
        return commandRepository.findByPuppyIdAndArchivedFalseOrderById(puppyId).stream()
                .map(command -> commandMapper.toResponse(command,
                        ExerciseRules.recentSuccesses(sessions, command.getId()),
                        ExerciseRules.recentAttempts(sessions, command.getId())))
                .toList();
    }

    public CommandResponse create(Long puppyId, CommandRequest request) {
        puppyService.requireExists(puppyId);
        Command command = commandRepository.saveAndFlush(new Command(puppyId, request.name().strip(), true));
        return commandMapper.toResponse(command, 0, 0);
    }

    public void delete(Long puppyId, Long commandId) {
        get(puppyId, commandId).setArchived(true);
    }

    /** An active command of this puppy, or 404. */
    public Command get(Long puppyId, Long commandId) {
        return commandRepository.findByIdAndPuppyIdAndArchivedFalse(commandId, puppyId)
                .orElseThrow(() -> new NotFoundException("Command"));
    }
}
