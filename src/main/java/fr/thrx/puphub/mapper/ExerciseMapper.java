package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.ExerciseRequest;
import fr.thrx.puphub.dto.ExerciseResponse;
import fr.thrx.puphub.model.ExerciseSession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ExerciseMapper {

    ExerciseResponse toResponse(ExerciseSession session, String commandName);

    @Mapping(target = "id", ignore = true)
    ExerciseSession toSession(ExerciseRequest request, Long puppyId);
}
