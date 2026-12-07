package com.gtog.solver.game;

/**
 * Who may call a single open without having put chips in by choice (a cold call; the blinds count as cold). Everyone
 * else facing that open folds, 3-bets or goes all-in. Every stored solve uses {@link #EVERYONE}: the other rules were
 * tried on the tournaments to tighten the early opens and did not (solver task, "Early opens: tree and exploration
 * tried"); they stay for calibration runs.
 */
public enum ColdCalls {
    EVERYONE("everyone"),
    BUTTON_AND_BLINDS("the BTN and the blinds"),
    BUTTON_AND_BIG_BLIND("the BTN and the BB"),
    BIG_BLIND("the BB only");

    /** The rule of the tournaments' stored solves. */
    static final ColdCalls TOURNAMENT = EVERYONE;

    private final String description;

    ColdCalls(String description) {
        this.description = description;
    }

    /**
     * The rule of a format: {@link #EVERYONE} for cash, {@link #TOURNAMENT} for the tournaments. The system property
     * {@code gtog.coldCalls} (a constant name) overrides it for calibration runs only.
     */
    public static ColdCalls of(Format format) {
        String override = System.getProperty("gtog.coldCalls");
        if (override != null) {
            return valueOf(override);
        }
        return format.tournament() ? TOURNAMENT : EVERYONE;
    }

    /** Whether {@code seat} may cold-call, at a table of {@code players} (the BTN is the third seat from the end). */
    public boolean allows(int seat, int players) {
        boolean button = seat == players - 3;
        boolean smallBlind = seat == players - 2;
        boolean bigBlind = seat == players - 1;
        return switch (this) {
            case EVERYONE -> true;
            case BUTTON_AND_BLINDS -> button || smallBlind || bigBlind;
            case BUTTON_AND_BIG_BLIND -> button || bigBlind;
            case BIG_BLIND -> bigBlind;
        };
    }

    public String description() {
        return description;
    }
}
