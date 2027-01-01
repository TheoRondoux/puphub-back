package fr.thrx.puphub.service;

import fr.thrx.puphub.dto.ReminderMessage;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.mapper.ReminderMessageMapper;
import fr.thrx.puphub.model.DayStep;
import fr.thrx.puphub.model.Puppy;
import fr.thrx.puphub.model.PuppyMember;
import fr.thrx.puphub.model.PushSubscription;
import fr.thrx.puphub.model.ReminderSettings;
import fr.thrx.puphub.model.StepCategory;
import fr.thrx.puphub.model.StepStatus;
import fr.thrx.puphub.repository.DayStepRepository;
import fr.thrx.puphub.repository.PuppyMemberRepository;
import fr.thrx.puphub.repository.PushSubscriptionRepository;
import fr.thrx.puphub.repository.ReminderSettingsRepository;
import fr.thrx.puphub.repository.SentReminderRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Decides which reminders are due. Sending them is left to the caller, once the transaction is over. */
@Service
@Transactional
@RequiredArgsConstructor
public class ReminderService {

    /** How late a reminder may still leave. Older ones, after an outage, are dropped. */
    private static final Duration LATENESS_ALLOWED = Duration.ofMinutes(5);
    private static final Duration HISTORY_KEPT = Duration.ofDays(2);

    /** A due reminder and the browsers to send it to. */
    public record DueReminder(ReminderMessage message, List<PushSubscription> recipients) {
    }

    private final DayService dayService;
    private final PuppyService puppyService;
    private final DayStepRepository stepRepository;
    private final ReminderSettingsRepository settingsRepository;
    private final PushSubscriptionRepository subscriptionRepository;
    private final PuppyMemberRepository memberRepository;
    private final SentReminderRepository sentReminderRepository;
    private final ReminderMessageMapper reminderMessageMapper;
    private final Clock clock;

    /** The puppies with at least one subscribed member. Also forgets old reminders. */
    public List<Long> subscribedPuppies() {
        sentReminderRepository.deleteOlderThan(LocalDateTime.now(clock).minus(HISTORY_KEPT));
        return subscriptionRepository.findSubscribedPuppyIds();
    }

    /** Takes the reminders of the puppy that are due now; none of them will be returned again. */
    public List<DueReminder> claimDue(Long puppyId) {
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES);
        Puppy puppy = puppyService.get(puppyId);
        LocalDate arrival = puppy.getArrivalDate();
        if (arrival != null && now.toLocalDate().isBefore(arrival)) {
            return List.of();
        }
        ReminderSettings settings = settingsRepository.findById(puppyId)
                .orElseThrow(() -> new NotFoundException("Puppy"));
        if (settings.isQuietHoursEnabled() && isQuiet(settings, now)) {
            return List.of();
        }

        List<PushSubscription> subscriptions = subscriptionRepository.findByPuppyId(puppyId);
        Map<String, PuppyMember> members = memberRepository.findByPuppyIdOrderByJoinedAtAscUsernameAsc(puppyId)
                .stream().collect(Collectors.toMap(PuppyMember::getUsername, Function.identity()));
        List<DueReminder> due = new ArrayList<>();
        // A walk just after midnight is announced the evening before, and a late evening step may be due after it.
        LocalDate first = now.minus(LATENESS_ALLOWED).toLocalDate();
        LocalDate last = now.plusMinutes(settings.getWalkReminderMinutesBefore()).toLocalDate();
        for (LocalDate date = first; !date.isAfter(last); date = date.plusDays(1)) {
            if (arrival != null && date.isBefore(arrival)) {
                continue;
            }
            // Nobody may have opened the app today.
            dayService.planIfNeeded(puppyId, date);
            for (DayStep step : stepRepository.findByPuppyIdAndDateOrderByPlannedTimeAscIdAsc(puppyId, date)) {
                if (isDue(step, settings, now)
                        && sentReminderRepository.claim(puppyId, step.getCategory(), plannedAt(step)) == 1) {
                    due.add(new DueReminder(reminderMessageMapper.toMessage(step, puppy.getName()),
                            wanting(step.getCategory(), subscriptions, members)));
                }
            }
        }
        return due;
    }

    private static List<PushSubscription> wanting(StepCategory category, List<PushSubscription> subscriptions,
            Map<String, PuppyMember> members) {
        return subscriptions.stream()
                .filter(subscription -> members.get(subscription.getUsername()).wants(category))
                .toList();
    }

    public void forget(PushSubscription subscription) {
        subscriptionRepository.deleteById(subscription.getId());
    }

    private static boolean isDue(DayStep step, ReminderSettings settings, LocalDateTime now) {
        StepCategory category = step.getCategory();
        if (step.getStatus() != StepStatus.TODO
                || category == StepCategory.EXERCISE || category == StepCategory.OTHER) {
            return false;
        }
        int lead = switch (step.getCategory()) {
            case WALK -> settings.getWalkReminderMinutesBefore();
            default -> 0;
        };
        LocalDateTime dueAt = plannedAt(step).minusMinutes(lead);
        return !dueAt.isAfter(now) && dueAt.isAfter(now.minus(LATENESS_ALLOWED))
                // A reminder that fell in the quiet hours is not sent when they end.
                && !(settings.isQuietHoursEnabled() && isQuiet(settings, dueAt));
    }

    private static boolean isQuiet(ReminderSettings settings, LocalDateTime moment) {
        return Cleanliness.isNight(moment.toLocalTime(), settings.getQuietStart(), settings.getQuietEnd());
    }

    private static LocalDateTime plannedAt(DayStep step) {
        return step.getDate().atTime(step.getPlannedTime());
    }
}
