package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.SolitudeStepRequest;
import fr.thrx.puphub.dto.SolitudeStepResponse;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.mapper.SolitudeStepMapper;
import fr.thrx.puphub.model.ExerciseSession;
import fr.thrx.puphub.model.SolitudeStep;
import fr.thrx.puphub.repository.ExerciseSessionRepository;
import fr.thrx.puphub.repository.SolitudeStepRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class SolitudeStepService {

    private final SolitudeStepMapper solitudeStepMapper;
    private final SolitudeStepRepository solitudeStepRepository;
    private final ExerciseSessionRepository sessionRepository;
    private final PuppyService puppyService;

    public List<SolitudeStepResponse> list(Long puppyId) {
        puppyService.requireExists(puppyId);
        int best = sessionRepository.findByPuppyIdOrderByOccurredAtDescIdDesc(puppyId).stream()
                .filter(session -> session.isSuccess() && session.getAloneMinutes() != null)
                .mapToInt(ExerciseSession::getAloneMinutes)
                .max().orElse(0);
        return solitudeStepRepository.findByPuppyIdOrderByMinutes(puppyId).stream()
                .map(step -> solitudeStepMapper.toResponse(step, best >= step.getMinutes()))
                .toList();
    }

    public SolitudeStepResponse create(Long puppyId, SolitudeStepRequest request) {
        puppyService.requireExists(puppyId);
        SolitudeStep step = solitudeStepRepository.saveAndFlush(new SolitudeStep(puppyId, request.minutes()));
        return solitudeStepMapper.toResponse(step, false);
    }

    public void delete(Long puppyId, Long stepId) {
        solitudeStepRepository.delete(solitudeStepRepository.findByIdAndPuppyId(stepId, puppyId)
                .orElseThrow(() -> new NotFoundException("Solitude step")));
    }
}
