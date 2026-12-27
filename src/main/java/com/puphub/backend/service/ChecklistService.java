package com.puphub.backend.service;

import com.puphub.backend.dto.ChecklistItemRequest;
import com.puphub.backend.dto.ChecklistItemResponse;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.ChecklistItem;
import com.puphub.backend.repository.ChecklistItemRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ChecklistService {

    private final ChecklistItemRepository itemRepository;
    private final PuppyService puppyService;

    @Transactional(readOnly = true)
    public List<ChecklistItemResponse> list(Long puppyId) {
        puppyService.requireExists(puppyId);
        return itemRepository.findByPuppyIdOrderById(puppyId).stream().map(ChecklistItemResponse::from).toList();
    }

    public ChecklistItemResponse create(Long puppyId, ChecklistItemRequest request) {
        puppyService.requireExists(puppyId);
        ChecklistItem item = new ChecklistItem();
        item.setPuppyId(puppyId);
        apply(item, request);
        return ChecklistItemResponse.from(itemRepository.save(item));
    }

    public ChecklistItemResponse update(Long puppyId, Long itemId, ChecklistItemRequest request) {
        ChecklistItem item = find(puppyId, itemId);
        apply(item, request);
        return ChecklistItemResponse.from(item);
    }

    public void delete(Long puppyId, Long itemId) {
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
