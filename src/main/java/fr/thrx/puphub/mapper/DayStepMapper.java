package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.DayStepRequest;
import fr.thrx.puphub.dto.DayStepResponse;
import fr.thrx.puphub.model.DayStep;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(uses = TextMapping.class)
public interface DayStepMapper {

    DayStepResponse toResponse(DayStep step);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "puppyId", ignore = true)
    @Mapping(target = "date", ignore = true)
    @Mapping(target = "generated", ignore = true)
    @Mapping(target = "title", qualifiedByName = "stripToNull")
    void update(DayStepRequest request, @MappingTarget DayStep step);
}
