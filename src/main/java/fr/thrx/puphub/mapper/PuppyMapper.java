package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.PuppyRequest;
import fr.thrx.puphub.dto.PuppyResponse;
import fr.thrx.puphub.model.MemberRole;
import fr.thrx.puphub.model.Puppy;
import java.time.Period;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(uses = TextMapping.class)
public interface PuppyMapper {

    PuppyResponse toResponse(Puppy puppy, PuppyResponse.Age age, boolean hasPhoto, MemberRole role);

    @Mapping(target = "months", expression = "java((int) period.toTotalMonths())")
    PuppyResponse.Age toAge(Period period);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "nightStreakGoal", ignore = true)
    @Mapping(target = "dayStreakGoal", ignore = true)
    @Mapping(target = "name", qualifiedByName = "strip")
    void update(PuppyRequest request, @MappingTarget Puppy puppy);
}
