package fr.thrx.puphub.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PuppyInvitation {

    @Id
    private Long puppyId;

    private String code;
    private LocalDateTime expiresAt;
}
