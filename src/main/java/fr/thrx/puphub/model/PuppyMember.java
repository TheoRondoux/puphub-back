package fr.thrx.puphub.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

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
}
