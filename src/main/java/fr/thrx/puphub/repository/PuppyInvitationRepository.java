package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.PuppyInvitation;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PuppyInvitationRepository extends JpaRepository<PuppyInvitation, Long> {

    Optional<PuppyInvitation> findByCode(String code);

    /** Returns 1 for the only caller who gets to use the code. */
    @Modifying
    @Query("delete from PuppyInvitation where code = :code")
    int consume(String code);
}
