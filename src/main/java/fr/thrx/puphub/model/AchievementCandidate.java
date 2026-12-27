package fr.thrx.puphub.model;


/** An achievement as computed from the recorded data, before looking at stored unlocks. */
public record AchievementCandidate(String code, AchievementCategory category, int progress, boolean started,
                                   Integer targetMinutes, String commandName, String requiredCode) {
}
