package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.ChecklistCategory;

public record ChecklistItemResponse(Long id, String label, boolean checked, ChecklistCategory category) {
}
