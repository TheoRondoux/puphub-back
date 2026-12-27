package com.puphub.backend.checklist;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChecklistItemRequest(@NotBlank @Size(max = 160) String label, boolean checked) {
}
