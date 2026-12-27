package com.puphub.backend.puppy;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record PuppyRequest(
        @NotBlank @Size(max = 60) String name,
        @PastOrPresent LocalDate birthDate,
        @Min(0) @Max(240) Integer ageAtArrivalMonths,
        LocalDate arrivalDate) {

    @AssertTrue(message = "birthDate, or both ageAtArrivalMonths and arrivalDate, is required")
    public boolean isAgeKnown() {
        return birthDate != null || (ageAtArrivalMonths != null && arrivalDate != null);
    }
}
