package com.gtog.spot;

import java.util.List;

/**
 * One spot: who acts, the pot and the amount to call, the choices, and the strategy as 169 rows (hand-ID order) of
 * percentages with one decimal, one per choice.
 */
public record SpotResponse(
        String format,
        String path,
        String actor,
        double potBb,
        double toCallBb,
        List<Choice> actions,
        List<double[]> strategy) {

    /** A choice; {@code childPath} is the spot after it, or null when the data has none (the hand or round ends). */
    public record Choice(ActionKind kind, Double sizeBb, String childPath) {}
}
