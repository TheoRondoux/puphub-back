package com.puphub.backend.puppy;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PuppyPhotoRepository extends JpaRepository<PuppyPhoto, Long> {
}
