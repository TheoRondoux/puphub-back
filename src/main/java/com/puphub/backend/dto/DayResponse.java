package com.puphub.backend.dto;

import java.time.LocalDate;
import java.util.List;

public record DayResponse(LocalDate date, long doneCount, int totalCount, List<DayStepResponse> steps) {
}
