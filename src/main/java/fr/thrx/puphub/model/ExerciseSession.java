package fr.thrx.puphub.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class ExerciseSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long puppyId;
    /** Username of who recorded it. */
    private String createdBy;
    private Long commandId;
    private Integer aloneMinutes;
    private boolean success;
    private LocalDateTime occurredAt;
    private String note;
}
