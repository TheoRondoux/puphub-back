package com.puphub.backend.checklist;

import com.puphub.backend.common.NotFoundException;
import com.puphub.backend.puppy.PuppyService;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/checklist")
@Transactional
@RequiredArgsConstructor
public class ChecklistController {

    private final ChecklistItemRepository itemRepository;
    private final PuppyService puppyService;

    @GetMapping
    List<ChecklistItemResponse> list(@PathVariable Long puppyId) {
        puppyService.requireExists(puppyId);
        return itemRepository.findByPuppyIdOrderById(puppyId).stream().map(ChecklistItemResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ChecklistItemResponse create(@PathVariable Long puppyId, @Valid @RequestBody ChecklistItemRequest request) {
        puppyService.requireExists(puppyId);
        ChecklistItem item = new ChecklistItem();
        item.setPuppyId(puppyId);
        apply(item, request);
        return ChecklistItemResponse.from(itemRepository.save(item));
    }

    @PutMapping("/{itemId}")
    ChecklistItemResponse update(@PathVariable Long puppyId, @PathVariable Long itemId,
                                 @Valid @RequestBody ChecklistItemRequest request) {
        ChecklistItem item = find(puppyId, itemId);
        apply(item, request);
        return ChecklistItemResponse.from(item);
    }

    @DeleteMapping("/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long itemId) {
        itemRepository.delete(find(puppyId, itemId));
    }

    private ChecklistItem find(Long puppyId, Long itemId) {
        return itemRepository.findByIdAndPuppyId(itemId, puppyId)
                .orElseThrow(() -> new NotFoundException("Checklist item"));
    }

    private void apply(ChecklistItem item, ChecklistItemRequest request) {
        item.setLabel(request.label().strip());
        item.setChecked(request.checked());
    }
}
