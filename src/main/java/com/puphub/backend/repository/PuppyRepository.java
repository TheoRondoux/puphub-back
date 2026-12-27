package com.puphub.backend.repository;

import com.puphub.backend.model.Puppy;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuppyRepository extends JpaRepository<Puppy, Long> {

    List<Puppy> findByOwner(String owner);

    boolean existsByOwner(String owner);

    boolean existsByIdAndOwner(Long id, String owner);
}
