package com.gtog.solver.game;

import java.util.List;

/** One of the 17 formats of the database ({@code V2__spot_model.sql}): game type, table size, stack and ante. */
public record Format(String code, boolean tournament, int tableSize, double stackBb, double anteBb) {

    public static final List<String> SIX_MAX = List.of("LJ", "HJ", "CO", "BTN", "SB", "BB");
    public static final List<String> NINE_MAX = List.of("UTG", "UTG+1", "UTG+2", "LJ", "HJ", "CO", "BTN", "SB", "BB");

    private static final int[] TOURNAMENT_DEPTHS = {100, 50, 30, 20, 15, 10, 8, 6};

    public static List<Format> all() {
        java.util.ArrayList<Format> formats = new java.util.ArrayList<>();
        formats.add(new Format("cash-6max-100bb", false, 6, 100, 0));
        for (int tableSize : new int[] {6, 9}) {
            for (int depth : TOURNAMENT_DEPTHS) {
                formats.add(new Format("mtt-" + tableSize + "max-" + depth + "bb", true, tableSize, depth, 1));
            }
        }
        return List.copyOf(formats);
    }

    public static Format byCode(String code) {
        return all().stream()
                .filter(format -> format.code().equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown format: " + code));
    }

    public List<String> positions() {
        return tableSize == 6 ? SIX_MAX : NINE_MAX;
    }

    /** Push/fold formats: below 12 BB the tree is open all-in or fold (section 3 of the solver task). */
    public boolean pushFold() {
        return tournament && stackBb < 12;
    }

    public TableState start() {
        return TableState.start(positions(), stackBb, anteBb);
    }
}
