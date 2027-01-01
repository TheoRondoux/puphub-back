package fr.thrx.puphub.service;

import fr.thrx.puphub.config.VapidConfig.Vapid;
import fr.thrx.puphub.model.PushSubscription;
import fr.thrx.puphub.service.ReminderService.DueReminder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** The scheduled sending. Deliberately not transactional: a slow push service must not hold the database. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderDispatcher {

    private final ReminderService reminderService;
    private final PushSender pushSender;
    private final Vapid vapid;
    private final JsonMapper jsonMapper;

    @Scheduled(cron = "${app.push.cron}", zone = "${app.time-zone}")
    public void dispatch() {
        if (vapid.webPush().isEmpty()) {
            return;
        }
        List<DueReminder> due = new ArrayList<>();
        for (Long puppyId : reminderService.subscribedPuppies()) {
            try {
                due.addAll(reminderService.claimDue(puppyId));
            } catch (RuntimeException exception) {
                log.warn("Could not prepare the reminders of puppy {}", puppyId, exception);
            }
        }
        // Closing the executor waits for the sends, each of which is bounded in time.
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (DueReminder reminder : due) {
                byte[] payload = jsonMapper.writeValueAsBytes(reminder.message());
                reminder.recipients().forEach(recipient -> executor.execute(() -> deliver(recipient, payload)));
            }
        }
    }

    private void deliver(PushSubscription recipient, byte[] payload) {
        try {
            if (pushSender.send(recipient, payload) == PushSender.Outcome.GONE) {
                reminderService.forget(recipient);
            }
        } catch (RuntimeException exception) {
            log.warn("Could not deliver a reminder", exception);
        }
    }
}
