package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.NeedRequest;
import fr.thrx.puphub.dto.NeedResponse;
import fr.thrx.puphub.model.Need;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper
public interface NeedMapper {

    NeedResponse toResponse(Need need);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "puppyId", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    void update(NeedRequest request, @MappingTarget Need need);
}
