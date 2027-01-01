package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.PushPreferencesBody;
import fr.thrx.puphub.model.PuppyMember;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper
public interface PushPreferencesMapper {

    PushPreferencesBody toBody(PuppyMember member);

    void update(PushPreferencesBody body, @MappingTarget PuppyMember member);
}
