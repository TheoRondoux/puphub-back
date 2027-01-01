package fr.thrx.puphub.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** An account with access to a puppy. */
@Entity
@Getter
@NoArgsConstructor
public class PuppyMember {

    /** Authelia username. */
    @Id
    private String username;

    private Long puppyId;

    @Enumerated(EnumType.STRING)
    private MemberRole role;

    private LocalDateTime joinedAt;

    /** The reminders this account wants on its devices. */
    @Setter
    private boolean walkReminderEnabled = true;
    @Setter
    private boolean mealReminderEnabled = true;
    @Setter
    private boolean solitudeReminderEnabled = true;

    public boolean wants(StepCategory category) {
        return switch (category) {
            case WALK -> walkReminderEnabled;
            case MEAL -> mealReminderEnabled;
            case SOLITUDE -> solitudeReminderEnabled;
            case EXERCISE, OTHER -> false;
        };
    }
}
