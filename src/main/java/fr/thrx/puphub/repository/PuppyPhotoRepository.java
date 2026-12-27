package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.PuppyPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuppyPhotoRepository extends JpaRepository<PuppyPhoto, Long> {
}
