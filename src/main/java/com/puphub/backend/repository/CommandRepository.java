package com.puphub.backend.repository;

import com.puphub.backend.model.Command;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommandRepository extends JpaRepository<Command, Long> {

    List<Command> findByPuppyIdAndArchivedFalseOrderById(Long puppyId);

    Optional<Command> findByIdAndPuppyIdAndArchivedFalse(Long id, Long puppyId);
}
