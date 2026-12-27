package com.puphub.backend.checklist;

public record ChecklistItemResponse(Long id, String label, boolean checked) {

    static ChecklistItemResponse from(ChecklistItem item) {
        return new ChecklistItemResponse(item.getId(), item.getLabel(), item.isChecked());
    }
}
