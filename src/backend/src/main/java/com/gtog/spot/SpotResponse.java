package com.gtog.spot;

import java.util.List;

/**
 * One spot: who acts, the pot and the amount to call, how often the solve reaches it, the choices, and the strategy as
 * 169 rows (hand-ID order) of percentages with one decimal, one per choice.
 *
 * <p>{@code reach} is the share of hands that get to the spot when everyone plays the solved strategy (0–1), or null
 * when the data has none (the approximate charts). Spots reached less than 0.1 % of the time are barely trained by the
 * solver, and the frontend flags them.
 */
public record SpotResponse(
        String format,
        String path,
        String actor,
        double potBb,
        double toCallBb,
        Double reach,
        List<Choice> actions,
        List<double[]> strategy) {

    /** A choice; {@code childPath} is the spot after it, or null when the data has none (the hand or round ends). */
    public record Choice(ActionKind kind, Double sizeBb, String childPath) {}
}
