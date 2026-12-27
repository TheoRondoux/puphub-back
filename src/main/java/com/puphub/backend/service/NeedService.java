package com.puphub.backend.service;

import com.puphub.backend.dto.DateRange;
import com.puphub.backend.dto.NeedRequest;
import com.puphub.backend.dto.NeedResponse;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.Need;
import com.puphub.backend.repository.NeedRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class NeedService {

    private final NeedRepository needRepository;
    private final PuppyService puppyService;
    private final AchievementService achievementService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<NeedResponse> list(Long puppyId, LocalDate from, LocalDate to) {
        puppyService.requireExists(puppyId);
        DateRange range = DateRange.of(from, to, LocalDate.now(clock));
        return needRepository
                .findByPuppyIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtDesc(
                        puppyId, range.start(), range.endExclusive())
                .stream().map(NeedResponse::from).toList();
    }

    public NeedResponse create(Long puppyId, NeedRequest request) {
        puppyService.requireExists(puppyId);
        Need need = new Need();
        need.setPuppyId(puppyId);
        apply(need, request);
        needRepository.save(need);
        achievementService.evaluate(puppyId);
        return NeedResponse.from(need);
    }

    public NeedResponse update(Long puppyId, Long needId, NeedRequest request) {
        Need need = find(puppyId, needId);
        apply(need, request);
        achievementService.evaluate(puppyId);
        return NeedResponse.from(need);
    }

    public void delete(Long puppyId, Long needId) {
        needRepository.delete(find(puppyId, needId));
    }

    private Need find(Long puppyId, Long needId) {
        return needRepository.findByIdAndPuppyId(needId, puppyId).orElseThrow(() -> new NotFoundException("Need"));
    }

    private void apply(Need need, NeedRequest request) {
        need.setType(request.type());
        need.setOccurredAt(request.occurredAt());
        need.setOutdoor(request.outdoor());
        need.setLocation(request.location());
        need.setNote(request.note());
    }
}
