package com.puphub.backend.dto;

import com.puphub.backend.model.Puppy;
import java.time.LocalDate;
import java.time.Period;

public record PuppyResponse(
        Long id,
        String name,
        LocalDate birthDate,
        Integer ageAtArrivalMonths,
        LocalDate arrivalDate,
        Age age,
        boolean hasPhoto) {

    public record Age(int months, int days) {
    }

    public static PuppyResponse from(Puppy puppy, LocalDate today, boolean hasPhoto) {
        Period period = Period.between(puppy.effectiveBirthDate(), today);
        return new PuppyResponse(puppy.getId(), puppy.getName(), puppy.getBirthDate(),
                puppy.getAgeAtArrivalMonths(), puppy.getArrivalDate(),
                new Age((int) period.toTotalMonths(), period.getDays()), hasPhoto);
    }
}
