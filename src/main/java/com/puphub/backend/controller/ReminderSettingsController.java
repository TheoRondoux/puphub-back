package com.puphub.backend.controller;

import com.puphub.backend.dto.ReminderSettingsBody;
import com.puphub.backend.service.ReminderSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/reminder-settings")
@RequiredArgsConstructor
public class ReminderSettingsController {

    private final ReminderSettingsService reminderSettingsService;

    @GetMapping
    ReminderSettingsBody get(@PathVariable Long puppyId) {
        return reminderSettingsService.get(puppyId);
    }

    @PutMapping
    ReminderSettingsBody update(@PathVariable Long puppyId,
            @Valid @RequestBody ReminderSettingsBody body) {
        return reminderSettingsService.update(puppyId, body);
    }
}
