package com.puphub.backend.exercise;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Command {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long puppyId;
    private String name;
    private boolean hasAchievement;
    /** Commands are archived rather than deleted so that past sessions keep their name. */
    private boolean archived;

    public Command(Long puppyId, String name, boolean hasAchievement) {
        this.puppyId = puppyId;
        this.name = name;
        this.hasAchievement = hasAchievement;
    }
}
