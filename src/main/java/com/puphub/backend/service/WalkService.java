package com.puphub.backend.service;

import com.puphub.backend.dto.DateRange;
import com.puphub.backend.dto.WalkRequest;
import com.puphub.backend.dto.WalkResponse;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.Walk;
import com.puphub.backend.repository.WalkRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class WalkService {

    private final WalkRepository walkRepository;
    private final PuppyService puppyService;
    private final DayService dayService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<WalkResponse> list(Long puppyId, LocalDate from, LocalDate to) {
        puppyService.requireExists(puppyId);
        DateRange range = DateRange.of(from, to, LocalDate.now(clock));
        return walkRepository
                .findByPuppyIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
                        puppyId, range.start(), range.endExclusive())
                .stream().map(WalkResponse::from).toList();
    }

    public WalkResponse create(Long puppyId, WalkRequest request) {
        puppyService.requireExists(puppyId);
        Walk walk = new Walk();
        walk.setPuppyId(puppyId);
        apply(walk, request);
        walkRepository.save(walk);
        dayService.completeWalkStep(puppyId, walk.getStartedAt(), walk.getLocation());
        return WalkResponse.from(walk);
    }

    public WalkResponse update(Long puppyId, Long walkId, WalkRequest request) {
        Walk walk = find(puppyId, walkId);
        apply(walk, request);
        return WalkResponse.from(walk);
    }

    public void delete(Long puppyId, Long walkId) {
        walkRepository.delete(find(puppyId, walkId));
    }

    private Walk find(Long puppyId, Long walkId) {
        return walkRepository.findByIdAndPuppyId(walkId, puppyId).orElseThrow(() -> new NotFoundException("Walk"));
    }

    private void apply(Walk walk, WalkRequest request) {
        walk.setStartedAt(request.startedAt());
        walk.setDurationMinutes(request.durationMinutes());
        walk.setLocation(request.location());
        walk.setNote(request.note());
    }
}
