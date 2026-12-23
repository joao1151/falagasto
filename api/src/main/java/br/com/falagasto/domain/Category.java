package br.com.falagasto.domain;

import java.util.Arrays;
import java.util.Optional;

public enum Category {
    GROCERIES,
    RESTAURANTS,
    TRANSPORT,
    HOUSING,
    HEALTH,
    LEISURE,
    EDUCATION,
    SHOPPING,
    OTHER;

    /** Lenient lookup: the model may answer in lower case, with spaces, or with something that does not exist. */
    public static Optional<Category> from(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String wanted = value.strip();
        return Arrays.stream(values()).filter(c -> c.name().equalsIgnoreCase(wanted)).findFirst();
    }
}
