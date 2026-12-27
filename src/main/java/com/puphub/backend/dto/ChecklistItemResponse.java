package com.puphub.backend.dto;

import com.puphub.backend.model.ChecklistItem;

public record ChecklistItemResponse(Long id, String label, boolean checked) {

    public static ChecklistItemResponse from(ChecklistItem item) {
        return new ChecklistItemResponse(item.getId(), item.getLabel(), item.isChecked());
    }
}
