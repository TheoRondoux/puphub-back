package com.puphub.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommandRequest(@NotBlank @Size(max = 60) String name) {
}
