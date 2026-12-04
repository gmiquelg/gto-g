package com.gtog.study;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

/** Preflop action stored for a hand. Serialized as lowercase text: {@code raise}, {@code call}, {@code fold}. */
public enum Action {
    RAISE,
    CALL,
    FOLD;

    @JsonValue
    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    @JsonCreator
    public static Action fromValue(String value) {
        for (Action action : values()) {
            if (action.value().equalsIgnoreCase(value)) {
                return action;
            }
        }
        throw new IllegalArgumentException("Unknown action: " + value);
    }
}
