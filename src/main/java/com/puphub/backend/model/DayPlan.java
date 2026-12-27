package com.puphub.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import java.io.Serializable;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Marks a day whose steps have already been generated from the reminder settings. */
@Entity
@IdClass(DayPlan.Key.class)
@Getter
@NoArgsConstructor
public class DayPlan {

    public record Key(Long puppyId, LocalDate day) implements Serializable {
    }

    @Id
    private Long puppyId;

    @Id
    private LocalDate day;
}
