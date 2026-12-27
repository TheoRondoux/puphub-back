package fr.thrx.puphub.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import java.io.Serializable;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@IdClass(AchievementUnlock.Key.class)
@Getter
@NoArgsConstructor
public class AchievementUnlock {

    public record Key(Long puppyId, AchievementCode code, Long reference) implements Serializable {
    }

    @Id
    private Long puppyId;

    @Id
    @Enumerated(EnumType.STRING)
    private AchievementCode code;

    @Id
    private Long reference;

    private LocalDate unlockedOn;

    @Setter
    private boolean acknowledged;

    public AchievementKey key() {
        return new AchievementKey(code, reference);
    }
}
