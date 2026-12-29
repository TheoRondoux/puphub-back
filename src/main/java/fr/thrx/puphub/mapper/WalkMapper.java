package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.WalkRequest;
import fr.thrx.puphub.dto.WalkResponse;
import fr.thrx.puphub.model.Walk;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper
public interface WalkMapper {

    WalkResponse toResponse(Walk walk);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "puppyId", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    void update(WalkRequest request, @MappingTarget Walk walk);
}
