package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.GoalsBody;
import fr.thrx.puphub.mapper.GoalMapper;
import fr.thrx.puphub.model.Puppy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GoalService {

    private final GoalMapper goalMapper;
    private final PuppyService puppyService;

    @Transactional(readOnly = true)
    public GoalsBody get(Long puppyId) {
        return goalMapper.toBody(puppyService.get(puppyId));
    }

    public GoalsBody update(Long puppyId, GoalsBody body) {
        Puppy puppy = puppyService.get(puppyId);
        goalMapper.update(body, puppy);
        return body;
    }
}
