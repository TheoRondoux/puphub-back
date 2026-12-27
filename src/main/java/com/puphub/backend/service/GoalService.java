package com.puphub.backend.service;

import com.puphub.backend.dto.GoalsBody;
import com.puphub.backend.model.Puppy;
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
