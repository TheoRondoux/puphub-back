package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.ChecklistItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, Long> {

    List<ChecklistItem> findByPuppyIdOrderById(Long puppyId);

    Optional<ChecklistItem> findByIdAndPuppyId(Long id, Long puppyId);
}
