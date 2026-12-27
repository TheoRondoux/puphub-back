package com.puphub.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Puppy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Authelia username of the account the puppy belongs to. */
    private String owner;
    private String name;
    private LocalDate birthDate;
    private Integer ageAtArrivalMonths;
    private LocalDate arrivalDate;
    private int nightStreakGoal = 7;
    private int dayStreakGoal = 7;

    /** The birth date if known, otherwise an estimate from the age on arrival day. */
    public LocalDate effectiveBirthDate() {
        return birthDate != null ? birthDate : arrivalDate.minusMonths(ageAtArrivalMonths);
    }
}
