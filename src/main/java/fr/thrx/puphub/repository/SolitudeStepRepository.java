package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.SolitudeStep;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolitudeStepRepository extends JpaRepository<SolitudeStep, Long> {

    List<SolitudeStep> findByPuppyIdOrderByMinutes(Long puppyId);

    Optional<SolitudeStep> findByIdAndPuppyId(Long id, Long puppyId);
}
