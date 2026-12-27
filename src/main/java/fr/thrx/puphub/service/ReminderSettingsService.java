package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.ReminderSettingsBody;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.mapper.ReminderSettingsMapper;
import fr.thrx.puphub.model.ReminderSettings;
import fr.thrx.puphub.repository.ReminderSettingsRepository;
import java.time.LocalTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ReminderSettingsService {

    private final ReminderSettingsMapper reminderSettingsMapper;
    private final ReminderSettingsRepository settingsRepository;
    private final DayService dayService;

    @EventListener
    void onPuppyCreated(PuppyCreatedEvent event) {
        ReminderSettings settings = new ReminderSettings();
        settings.setPuppyId(event.puppyId());
        settings.getWalkTimes().addAll(List.of(LocalTime.of(8, 0), LocalTime.of(12, 30), LocalTime.of(14, 20),
                LocalTime.of(17, 0), LocalTime.of(21, 0)));
        settings.getMealTimes().addAll(List.of(LocalTime.of(7, 30), LocalTime.of(12, 0), LocalTime.of(18, 30)));
        settingsRepository.save(settings);
    }

    @Transactional(readOnly = true)
    public ReminderSettingsBody get(Long puppyId) {
        return reminderSettingsMapper.toBody(findSettings(puppyId));
    }

    /** Saves the settings, then brings the upcoming days in line with them. */
    public ReminderSettingsBody update(Long puppyId, ReminderSettingsBody body) {
        ReminderSettings settings = findSettings(puppyId);
        reminderSettingsMapper.update(body, settings);

        dayService.rebuildUpcomingDays(settings);
        return reminderSettingsMapper.toBody(settings);
    }

    private ReminderSettings findSettings(Long puppyId) {
        return settingsRepository.findById(puppyId).orElseThrow(() -> new NotFoundException("Puppy"));
    }
}
