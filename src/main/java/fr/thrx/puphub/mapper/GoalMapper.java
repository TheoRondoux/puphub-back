package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.GoalsBody;
import fr.thrx.puphub.model.Puppy;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper
public interface GoalMapper {

    GoalsBody toBody(Puppy puppy);

    // Only the goals are taken from the body; the rest of the puppy is left alone.
    @BeanMapping(unmappedTargetPolicy = ReportingPolicy.IGNORE)
    void update(GoalsBody body, @MappingTarget Puppy puppy);
}
