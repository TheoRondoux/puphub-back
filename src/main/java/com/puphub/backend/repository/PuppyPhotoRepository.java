package com.puphub.backend.repository;

import com.puphub.backend.model.PuppyPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuppyPhotoRepository extends JpaRepository<PuppyPhoto, Long> {
}
