package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.ChecklistCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A missing category keeps the current one (PREPARATION for a new item). */
public record ChecklistItemRequest(@NotBlank @Size(max = 160) String label, boolean checked,
        ChecklistCategory category) {
}
