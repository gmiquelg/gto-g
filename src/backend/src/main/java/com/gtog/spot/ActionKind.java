package com.gtog.spot;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

/** A preflop choice. Stored and sent as lowercase text; written in paths as one letter. */
public enum ActionKind {
    FOLD('F'),
    CHECK('X'),
    CALL('C'),
    RAISE('R'),
    ALLIN('A');

    private final char letter;

    ActionKind(char letter) {
        this.letter = letter;
    }

    char letter() {
        return letter;
    }

    @JsonValue
    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    static ActionKind fromValue(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }

    static ActionKind fromLetter(char letter) {
        for (ActionKind kind : values()) {
            if (kind.letter == letter) {
                return kind;
            }
        }
        throw new IllegalArgumentException("Unknown action letter: " + letter);
    }
}
