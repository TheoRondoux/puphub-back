package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.ReminderSettingsBody;
import fr.thrx.puphub.model.ReminderSettings;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper
public interface ReminderSettingsMapper {

    ReminderSettingsBody toBody(ReminderSettings settings);

    @Mapping(target = "puppyId", ignore = true)
    void update(ReminderSettingsBody body, @MappingTarget ReminderSettings settings);
}
