package com.puphub.backend.walk;

import com.puphub.backend.common.DateRange;
import com.puphub.backend.common.NotFoundException;
import com.puphub.backend.puppy.PuppyService;
import com.puphub.backend.routine.DayService;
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
@RequestMapping("/api/v1/puppies/{puppyId}/walks")
@Transactional
@RequiredArgsConstructor
public class WalkController {

    private final WalkRepository walkRepository;
    private final PuppyService puppyService;
    private final DayService dayService;
    private final Clock clock;

    @GetMapping
    List<WalkResponse> list(@PathVariable Long puppyId,
                            @RequestParam(required = false) LocalDate from,
                            @RequestParam(required = false) LocalDate to) {
        puppyService.requireExists(puppyId);
        DateRange range = DateRange.of(from, to, LocalDate.now(clock));
        return walkRepository
                .findByPuppyIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
                        puppyId, range.start(), range.endExclusive())
                .stream().map(WalkResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    WalkResponse create(@PathVariable Long puppyId, @Valid @RequestBody WalkRequest request) {
        puppyService.requireExists(puppyId);
        Walk walk = new Walk();
        walk.setPuppyId(puppyId);
        apply(walk, request);
        walkRepository.save(walk);
        dayService.completeWalkStep(puppyId, walk.getStartedAt(), walk.getLocation());
        return WalkResponse.from(walk);
    }

    @PutMapping("/{walkId}")
    WalkResponse update(@PathVariable Long puppyId, @PathVariable Long walkId,
                        @Valid @RequestBody WalkRequest request) {
        Walk walk = find(puppyId, walkId);
        apply(walk, request);
        return WalkResponse.from(walk);
    }

    @DeleteMapping("/{walkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long walkId) {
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
