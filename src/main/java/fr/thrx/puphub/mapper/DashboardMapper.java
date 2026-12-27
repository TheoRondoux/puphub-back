package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.AchievementResponse;
import fr.thrx.puphub.dto.DashboardResponse;
import fr.thrx.puphub.dto.DayStepResponse;
import fr.thrx.puphub.dto.NeedResponse;
import fr.thrx.puphub.dto.PuppyResponse;
import fr.thrx.puphub.dto.WalkResponse;
import java.time.LocalDate;
import java.util.List;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.NullValueMappingStrategy;

@Mapper
public interface DashboardMapper {

    DashboardResponse toResponse(
            LocalDate date,
            PuppyResponse puppy,
            DashboardResponse.Cleanliness cleanliness,
            DashboardResponse.Walks walks,
            DashboardResponse.Solitude solitude,
            List<DayStepResponse> upcomingSteps,
            List<NeedResponse> latestNeeds,
            WalkResponse latestWalk,
            List<AchievementResponse> achievements,
            List<AchievementResponse> newAchievements);

    DashboardResponse.Cleanliness toCleanliness(long outdoorToday, int totalToday, int dryNightsLastWeek);

    DashboardResponse.Walks toWalks(int today, int thisWeek, int minutesThisWeek);

    // Both may be null: the object must still be there.
    @BeanMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    DashboardResponse.Solitude toSolitude(Integer reachedMinutes, Integer nextMinutes);
}
