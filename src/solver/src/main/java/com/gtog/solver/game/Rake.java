package com.gtog.solver.game;

import java.util.Locale;

/**
 * The rake taken from a pot that reaches the flop or an all-in showdown (no flop, no drop): {@code share} of the pot,
 * at most {@code capBb}.
 */
public record Rake(double share, double capBb) {

    public static final Rake NONE = new Rake(0, 0);

    /**
     * Cash: a usual online rake at high stakes, 5 % up to 0.6 BB (the reference solutions do not state theirs). The
     * callers' values in those solutions lose more than this to the rake: realization 7 gives the rest to the preflop
     * aggressor (its initiative) instead. {@code V3_49} was solved with 16.4 % up to 1.4 BB, read then as rake that
     * both players pay. The system property {@code gtog.rake} ("share,cap", such as "0.05,3") overrides it.
     */
    public static final Rake CASH = new Rake(0.05, 0.6);

    public static Rake of(Format format) {
        if (format.tournament()) {
            return NONE;
        }
        String override = System.getProperty("gtog.rake");
        if (override != null) {
            String[] parts = override.split(",");
            return new Rake(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]));
        }
        return CASH;
    }

    /** What the winners of a pot of {@code pot} BB share after the rake. */
    public double kept(double pot) {
        return pot - Math.min(capBb, share * pot);
    }

    @Override
    public String toString() {
        return share == 0
                ? "no rake"
                : String.format(
                        Locale.ROOT, "rake %s %% up to %s BB", Amounts.format(share * 100), Amounts.format(capBb));
    }
}
