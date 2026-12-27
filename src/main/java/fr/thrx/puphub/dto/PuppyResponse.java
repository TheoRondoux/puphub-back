package fr.thrx.puphub.dto;

import java.time.LocalDate;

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
}
