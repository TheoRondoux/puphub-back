package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.ReminderSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReminderSettingsRepository extends JpaRepository<ReminderSettings, Long> {
}
