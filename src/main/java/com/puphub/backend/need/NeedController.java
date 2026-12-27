package com.puphub.backend.need;

import com.puphub.backend.achievement.AchievementService;
import com.puphub.backend.common.DateRange;
import com.puphub.backend.common.NotFoundException;
import com.puphub.backend.puppy.PuppyService;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/needs")
@Transactional
@RequiredArgsConstructor
public class NeedController {

    private final NeedRepository needRepository;
    private final PuppyService puppyService;
    private final AchievementService achievementService;
    private final Clock clock;

    @GetMapping
    List<NeedResponse> list(@PathVariable Long puppyId,
                            @RequestParam(required = false) LocalDate from,
                            @RequestParam(required = false) LocalDate to) {
        puppyService.requireExists(puppyId);
        DateRange range = DateRange.of(from, to, LocalDate.now(clock));
        return needRepository
                .findByPuppyIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtDesc(
                        puppyId, range.start(), range.endExclusive())
                .stream().map(NeedResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NeedResponse create(@PathVariable Long puppyId, @Valid @RequestBody NeedRequest request) {
        puppyService.requireExists(puppyId);
        Need need = new Need();
        need.setPuppyId(puppyId);
        apply(need, request);
        needRepository.save(need);
        achievementService.evaluate(puppyId);
        return NeedResponse.from(need);
    }

    @PutMapping("/{needId}")
    NeedResponse update(@PathVariable Long puppyId, @PathVariable Long needId,
                        @Valid @RequestBody NeedRequest request) {
        Need need = find(puppyId, needId);
        apply(need, request);
        achievementService.evaluate(puppyId);
        return NeedResponse.from(need);
    }

    @DeleteMapping("/{needId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long needId) {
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
