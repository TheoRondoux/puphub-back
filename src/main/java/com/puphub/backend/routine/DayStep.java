package com.puphub.backend.routine;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class DayStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long puppyId;

    @Column(name = "day")
    private LocalDate date;

    private String title;

    @Enumerated(EnumType.STRING)
    private StepCategory category;

    @Enumerated(EnumType.STRING)
    private StepStatus status = StepStatus.TODO;

    private LocalTime plannedTime;
    private LocalTime actualTime;
    private String location;
    private String note;
    /** True when created from the reminder settings, false when added by hand. */
    private boolean generated;
}
