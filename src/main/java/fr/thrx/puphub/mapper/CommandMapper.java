package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.CommandResponse;
import fr.thrx.puphub.model.Command;
import org.mapstruct.Mapper;

@Mapper
public interface CommandMapper {

    CommandResponse toResponse(Command command, int recentSuccesses, int recentAttempts);
}
