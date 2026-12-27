package fr.thrx.puphub.mapper;

import fr.thrx.puphub.dto.AchievementResponse;
import fr.thrx.puphub.dto.AchievementsResponse;
import fr.thrx.puphub.model.AchievementCandidate;
import fr.thrx.puphub.model.AchievementStatus;
import fr.thrx.puphub.model.AchievementUnlock;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface AchievementMapper {

    @Mapping(target = "code", source = "candidate.code")
    @Mapping(target = "status", constant = "UNLOCKED")
    @Mapping(target = "progressPercent", constant = "100")
    @Mapping(target = "requiredMinutes", ignore = true)
    AchievementResponse toUnlocked(AchievementCandidate candidate, AchievementUnlock unlock);

    @Mapping(target = "progressPercent", source = "candidate.progress")
    @Mapping(target = "unlockedOn", ignore = true)
    @Mapping(target = "acknowledged", constant = "false")
    AchievementResponse toPending(AchievementCandidate candidate, AchievementStatus status);

    AchievementsResponse toResponse(long unlockedCount, int totalCount, List<AchievementResponse> achievements);
}
