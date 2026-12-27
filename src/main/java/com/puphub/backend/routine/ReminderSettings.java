package com.puphub.backend.routine;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.time.LocalTime;
import java.util.Set;
import java.util.TreeSet;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SortNatural;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class ReminderSettings {

    @Id
    private Long puppyId;

    @ElementCollection
    @CollectionTable(name = "reminder_walk_time", joinColumns = @JoinColumn(name = "puppy_id"))
    @Column(name = "time")
    @SortNatural
    private Set<LocalTime> walkTimes = new TreeSet<>();

    @ElementCollection
    @CollectionTable(name = "reminder_meal_time", joinColumns = @JoinColumn(name = "puppy_id"))
    @Column(name = "time")
    @SortNatural
    private Set<LocalTime> mealTimes = new TreeSet<>();

    private boolean walkReminderEnabled = true;
    @Column(name = "walk_reminder_minutes")
    private int walkReminderMinutesBefore = 10;
    private boolean mealReminderEnabled = true;
    private boolean solitudeReminderEnabled = true;
    private LocalTime solitudeTime = LocalTime.of(16, 0);
    private boolean quietHoursEnabled = true;
    private LocalTime quietStart = LocalTime.of(22, 0);
    private LocalTime quietEnd = LocalTime.of(7, 0);
}
