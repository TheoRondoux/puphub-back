package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.GoalsBody;
import fr.thrx.puphub.model.Puppy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GoalService {

    private final PuppyService puppyService;

    @Transactional(readOnly = true)
    public GoalsBody get(Long puppyId) {
        Puppy puppy = puppyService.get(puppyId);
        return new GoalsBody(puppy.getNightStreakGoal(), puppy.getDayStreakGoal());
    }

    public GoalsBody update(Long puppyId, GoalsBody body) {
        Puppy puppy = puppyService.get(puppyId);
        puppy.setNightStreakGoal(body.nightStreakGoal());
        puppy.setDayStreakGoal(body.dayStreakGoal());
        return body;
    }
}
