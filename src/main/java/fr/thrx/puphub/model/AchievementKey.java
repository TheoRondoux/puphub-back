package fr.thrx.puphub.model;

/** Identifies one achievement: the reference is the duration or command it is about, 0 if there is none. */
public record AchievementKey(AchievementCode code, long reference) {

    public static AchievementKey of(AchievementCode code, Integer targetMinutes, Long commandId) {
        long reference = switch (code) {
            case ALONE -> targetMinutes == null ? 0 : targetMinutes;
            case COMMAND -> commandId == null ? 0 : commandId;
            case HOUSE_TRAINED_NIGHT, HOUSE_TRAINED_DAY, PERFECT_PUPPY -> 0;
        };
        return new AchievementKey(code, reference);
    }
}
