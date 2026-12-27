package com.puphub.backend.controller;

import com.puphub.backend.dto.ChecklistItemRequest;
import com.puphub.backend.dto.ChecklistItemResponse;
import com.puphub.backend.service.ChecklistService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
@RequiredArgsConstructor
public class ChecklistController {

    private final ChecklistService checklistService;

    @GetMapping
    List<ChecklistItemResponse> list(@PathVariable Long puppyId) {
        return checklistService.list(puppyId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ChecklistItemResponse create(@PathVariable Long puppyId, @Valid @RequestBody ChecklistItemRequest request) {
        return checklistService.create(puppyId, request);
    }

    @PutMapping("/{itemId}")
    ChecklistItemResponse update(@PathVariable Long puppyId, @PathVariable Long itemId,
            @Valid @RequestBody ChecklistItemRequest request) {
        return checklistService.update(puppyId, itemId, request);
    }

    @DeleteMapping("/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long itemId) {
        checklistService.delete(puppyId, itemId);
    }
}
