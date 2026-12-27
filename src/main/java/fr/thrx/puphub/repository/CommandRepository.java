package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.Command;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommandRepository extends JpaRepository<Command, Long> {

    List<Command> findByPuppyIdAndArchivedFalseOrderById(Long puppyId);

    Optional<Command> findByIdAndPuppyIdAndArchivedFalse(Long id, Long puppyId);
}
