package fr.thrx.puphub.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
public class Need {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long puppyId;
    /** Username of who recorded it. */
    private String createdBy;

    @Enumerated(EnumType.STRING)
    private NeedType type;

    private LocalDateTime occurredAt;
    /** False means it was an accident indoors. */
    private boolean outdoor;
    private String location;
    private String note;
}
