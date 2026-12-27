package com.puphub.backend.service;

import com.puphub.backend.dto.CommandRequest;
import com.puphub.backend.dto.CommandResponse;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.Command;
import com.puphub.backend.model.ExerciseSession;
import com.puphub.backend.repository.CommandRepository;
import com.puphub.backend.repository.ExerciseSessionRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class CommandService {

    private final CommandRepository commandRepository;
    private final ExerciseSessionRepository sessionRepository;
    private final PuppyService puppyService;

    public List<CommandResponse> list(Long puppyId) {
        puppyService.requireExists(puppyId);
        List<ExerciseSession> sessions = sessionRepository.findByPuppyIdOrderByOccurredAtDescIdDesc(puppyId);
        return commandRepository.findByPuppyIdAndArchivedFalseOrderById(puppyId).stream()
                .map(command -> new CommandResponse(command.getId(), command.getName(),
                        ExerciseRules.recentSuccesses(sessions, command.getId()),
                        ExerciseRules.recentAttempts(sessions, command.getId())))
                .toList();
    }

    public CommandResponse create(Long puppyId, CommandRequest request) {
        puppyService.requireExists(puppyId);
        Command command = commandRepository.saveAndFlush(new Command(puppyId, request.name().strip(), true));
        return new CommandResponse(command.getId(), command.getName(), 0, 0);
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
