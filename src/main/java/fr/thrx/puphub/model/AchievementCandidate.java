package fr.thrx.puphub.model;

/** An achievement as computed from the recorded data, before looking at stored unlocks. */
public record AchievementCandidate(AchievementCode code, AchievementCategory category, int progress, boolean started,
                                   Integer targetMinutes, Long commandId, String commandName,
                                   Integer requiredMinutes) {

    public AchievementKey key() {
        return AchievementKey.of(code, targetMinutes, commandId);
    }
}
