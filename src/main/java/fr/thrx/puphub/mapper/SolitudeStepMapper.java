package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.SolitudeStepResponse;
import fr.thrx.puphub.model.SolitudeStep;
import org.mapstruct.Mapper;

@Mapper
public interface SolitudeStepMapper {

    SolitudeStepResponse toResponse(SolitudeStep step, boolean reached);
}
