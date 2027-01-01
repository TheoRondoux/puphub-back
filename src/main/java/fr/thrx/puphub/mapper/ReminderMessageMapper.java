package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.ReminderMessage;
import fr.thrx.puphub.model.DayStep;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ReminderMessageMapper {

    @Mapping(target = "type", source = "step.category")
    ReminderMessage toMessage(DayStep step, String puppyName);
}
