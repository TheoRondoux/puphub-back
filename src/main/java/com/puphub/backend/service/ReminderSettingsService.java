package com.puphub.backend.service;

import com.puphub.backend.dto.ReminderSettingsBody;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.ReminderSettings;
import com.puphub.backend.repository.ReminderSettingsRepository;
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
        return ReminderSettingsBody.from(findSettings(puppyId));
    }

    /** Saves the settings, then brings the upcoming days in line with them. */
    public ReminderSettingsBody update(Long puppyId, ReminderSettingsBody body) {
        ReminderSettings settings = findSettings(puppyId);
        settings.getWalkTimes().clear();
        settings.getWalkTimes().addAll(body.walkTimes());
        settings.getMealTimes().clear();
        settings.getMealTimes().addAll(body.mealTimes());
        settings.setWalkReminderEnabled(body.walkReminderEnabled());
        settings.setWalkReminderMinutesBefore(body.walkReminderMinutesBefore());
        settings.setMealReminderEnabled(body.mealReminderEnabled());
        settings.setSolitudeReminderEnabled(body.solitudeReminderEnabled());
        settings.setSolitudeTime(body.solitudeTime());
        settings.setQuietHoursEnabled(body.quietHoursEnabled());
        settings.setQuietStart(body.quietStart());
        settings.setQuietEnd(body.quietEnd());

        dayService.rebuildUpcomingDays(settings);
        return ReminderSettingsBody.from(settings);
    }

    private ReminderSettings findSettings(Long puppyId) {
        return settingsRepository.findById(puppyId).orElseThrow(() -> new NotFoundException("Puppy"));
    }
}
