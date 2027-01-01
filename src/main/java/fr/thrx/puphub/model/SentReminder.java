package fr.thrx.puphub.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Marks a reminder as taken care of. */
@Entity
@IdClass(SentReminder.Key.class)
@Getter
@NoArgsConstructor
public class SentReminder {

    public record Key(Long puppyId, StepCategory category, LocalDateTime plannedAt) implements Serializable {
    }

    @Id
    private Long puppyId;

    @Id
    @Enumerated(EnumType.STRING)
    private StepCategory category;

    @Id
    private LocalDateTime plannedAt;
}
