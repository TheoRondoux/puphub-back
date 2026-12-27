package fr.thrx.puphub.mapper;

import org.mapstruct.Named;

/** Text conversions that a mapper applies only where it asks for them by name. */
public final class TextMapping {

    private TextMapping() {
    }

    @Named("strip")
    public static String strip(String text) {
        return text == null ? null : text.strip();
    }

    @Named("stripToNull")
    public static String stripToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
