package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.ExerciseRequest;
import fr.thrx.puphub.dto.ExerciseResponse;
import fr.thrx.puphub.model.ExerciseSession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface ExerciseMapper {

    ExerciseResponse toResponse(ExerciseSession session, String commandName);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    ExerciseSession toSession(ExerciseRequest request, Long puppyId);

    /** Replaces the session with the request, except that an omitted date keeps the recorded one. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "puppyId", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "occurredAt", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(ExerciseRequest request, @MappingTarget ExerciseSession session);
}
