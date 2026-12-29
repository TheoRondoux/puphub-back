package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.Puppy;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuppyRepository extends JpaRepository<Puppy, Long> {
}
