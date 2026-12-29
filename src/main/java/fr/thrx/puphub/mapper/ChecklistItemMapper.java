package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.ChecklistItemRequest;
import fr.thrx.puphub.dto.ChecklistItemResponse;
import fr.thrx.puphub.model.ChecklistItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(uses = TextMapping.class)
public interface ChecklistItemMapper {

    ChecklistItemResponse toResponse(ChecklistItem item);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "puppyId", ignore = true)
    @Mapping(target = "label", qualifiedByName = "strip")
    @Mapping(target = "category", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(ChecklistItemRequest request, @MappingTarget ChecklistItem item);
}
