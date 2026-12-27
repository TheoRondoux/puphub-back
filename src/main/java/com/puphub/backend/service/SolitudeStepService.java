package com.puphub.backend.service;

import com.puphub.backend.dto.SolitudeStepRequest;
import com.puphub.backend.dto.SolitudeStepResponse;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.ExerciseSession;
import com.puphub.backend.model.SolitudeStep;
import com.puphub.backend.repository.ExerciseSessionRepository;
import com.puphub.backend.repository.SolitudeStepRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class SolitudeStepService {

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
                .map(step -> new SolitudeStepResponse(step.getId(), step.getMinutes(), best >= step.getMinutes()))
                .toList();
    }

    public SolitudeStepResponse create(Long puppyId, SolitudeStepRequest request) {
        puppyService.requireExists(puppyId);
        SolitudeStep step = solitudeStepRepository.saveAndFlush(new SolitudeStep(puppyId, request.minutes()));
        return new SolitudeStepResponse(step.getId(), step.getMinutes(), false);
    }

    public void delete(Long puppyId, Long stepId) {
        solitudeStepRepository.delete(solitudeStepRepository.findByIdAndPuppyId(stepId, puppyId)
                .orElseThrow(() -> new NotFoundException("Solitude step")));
    }
}
