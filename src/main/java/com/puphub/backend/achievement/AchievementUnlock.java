package com.puphub.backend.achievement;

import jakarta.persistence.Entity;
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

    public record Key(Long puppyId, String code) implements Serializable {
    }

    @Id
    private Long puppyId;

    @Id
    private String code;

    private LocalDate unlockedOn;

    @Setter
    private boolean acknowledged;
}
