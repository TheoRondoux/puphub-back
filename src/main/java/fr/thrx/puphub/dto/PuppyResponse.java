package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.MemberRole;
import java.time.LocalDate;

public record PuppyResponse(
        Long id,
        String name,
        LocalDate birthDate,
        Integer ageAtArrivalMonths,
        LocalDate arrivalDate,
        Age age,
        boolean hasPhoto,
        /** Role of the account asking. */
        MemberRole role) {

    public record Age(int months, int days) {
    }
}
