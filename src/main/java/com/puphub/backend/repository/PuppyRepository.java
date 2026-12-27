package com.puphub.backend.repository;

import com.puphub.backend.model.Puppy;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuppyRepository extends JpaRepository<Puppy, Long> {

    Optional<Puppy> findByOwner(String owner);

    boolean existsByOwner(String owner);
}
