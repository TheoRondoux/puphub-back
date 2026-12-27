package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.ChecklistItemRequest;
import fr.thrx.puphub.dto.ChecklistItemResponse;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.mapper.ChecklistItemMapper;
import fr.thrx.puphub.model.ChecklistItem;
import fr.thrx.puphub.repository.ChecklistItemRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ChecklistService {

    private final ChecklistItemMapper checklistItemMapper;
    private final ChecklistItemRepository itemRepository;
    private final PuppyService puppyService;

    @Transactional(readOnly = true)
    public List<ChecklistItemResponse> list(Long puppyId) {
        puppyService.requireExists(puppyId);
        return itemRepository.findByPuppyIdOrderById(puppyId).stream().map(checklistItemMapper::toResponse).toList();
    }

    public ChecklistItemResponse create(Long puppyId, ChecklistItemRequest request) {
        puppyService.requireExists(puppyId);
        ChecklistItem item = new ChecklistItem();
        item.setPuppyId(puppyId);
        checklistItemMapper.update(request, item);
        return checklistItemMapper.toResponse(itemRepository.save(item));
    }

    public ChecklistItemResponse update(Long puppyId, Long itemId, ChecklistItemRequest request) {
        ChecklistItem item = find(puppyId, itemId);
        checklistItemMapper.update(request, item);
        return checklistItemMapper.toResponse(item);
    }

    public void delete(Long puppyId, Long itemId) {
        itemRepository.delete(find(puppyId, itemId));
    }

    private ChecklistItem find(Long puppyId, Long itemId) {
        return itemRepository.findByIdAndPuppyId(itemId, puppyId)
                .orElseThrow(() -> new NotFoundException("Checklist item"));
    }
}
