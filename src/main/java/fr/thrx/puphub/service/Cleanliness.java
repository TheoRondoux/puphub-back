package fr.thrx.puphub.service;

import fr.thrx.puphub.model.Need;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Streaks without accident. A night starts on its evening date and ends the next morning.
 * A day is only trusted when a need was recorded on it: an empty day proves nothing.
 * A night is dry unless an accident was recorded during it, from the first recorded need onwards.
 */
public record Cleanliness(int dayStreak, int nightStreak, int dryNightsLastWeek) {

    public static Cleanliness of(List<Need> needs, LocalDateTime now, LocalTime nightStart, LocalTime nightEnd) {
        Set<LocalDate> trackedDays = needs.stream()
                .map(need -> need.getOccurredAt().toLocalDate())
                .collect(Collectors.toSet());
        Set<LocalDate> dayAccidents = needs.stream()
                .filter(need -> !need.isOutdoor() && !isNight(need.getOccurredAt().toLocalTime(), nightStart, nightEnd))
                .map(need -> need.getOccurredAt().toLocalDate())
                .collect(Collectors.toSet());
        Set<LocalDate> wetNights = needs.stream()
                .filter(need -> !need.isOutdoor() && isNight(need.getOccurredAt().toLocalTime(), nightStart, nightEnd))
                .map(need -> nightOf(need.getOccurredAt(), nightStart, nightEnd))
                .collect(Collectors.toSet());

        LocalDate today = now.toLocalDate();

        // Today is still running: it only counts once it is over, but an accident already breaks the streak.
        int dayStreak = 0;
        if (!dayAccidents.contains(today)) {
            for (LocalDate day = today.minusDays(1);
                 trackedDays.contains(day) && !dayAccidents.contains(day);
                 day = day.minusDays(1)) {
                dayStreak++;
            }
        }

        LocalDate lastFinishedNight = lastFinishedNight(now, nightStart, nightEnd);

        // Nothing is known about the nights before the follow-up started.
        LocalDate firstNight = needs.stream()
                .map(need -> isNight(need.getOccurredAt().toLocalTime(), nightStart, nightEnd)
                        ? nightOf(need.getOccurredAt(), nightStart, nightEnd)
                        : need.getOccurredAt().toLocalDate())
                .min(LocalDate::compareTo)
                .orElse(null);

        int nightStreak = 0;
        // As for days, an accident during the night in progress already breaks the streak.
        if (wetNights.stream().noneMatch(night -> night.isAfter(lastFinishedNight))) {
            for (LocalDate night = lastFinishedNight;
                 isFollowed(night, firstNight) && !wetNights.contains(night);
                 night = night.minusDays(1)) {
                nightStreak++;
            }
        }

        int dryNights = 0;
        for (int offset = 0; offset < 7; offset++) {
            LocalDate night = lastFinishedNight.minusDays(offset);
            if (isFollowed(night, firstNight) && !wetNights.contains(night)) {
                dryNights++;
            }
        }
        return new Cleanliness(dayStreak, nightStreak, dryNights);
    }

    private static boolean isFollowed(LocalDate night, LocalDate firstNight) {
        return firstNight != null && !night.isBefore(firstNight);
    }

    private static LocalDate lastFinishedNight(LocalDateTime now, LocalTime start, LocalTime end) {
        // A night crossing midnight ends the day after the one it is named after.
        LocalDate latest = start.isAfter(end) ? now.toLocalDate().minusDays(1) : now.toLocalDate();
        return now.toLocalTime().isBefore(end) ? latest.minusDays(1) : latest;
    }

    private static boolean isNight(LocalTime time, LocalTime start, LocalTime end) {
        return start.isAfter(end)
                ? !time.isBefore(start) || time.isBefore(end)
                : !time.isBefore(start) && time.isBefore(end);
    }

    private static LocalDate nightOf(LocalDateTime moment, LocalTime start, LocalTime end) {
        boolean afterMidnight = start.isAfter(end) && moment.toLocalTime().isBefore(end);
        return afterMidnight ? moment.toLocalDate().minusDays(1) : moment.toLocalDate();
    }
}
