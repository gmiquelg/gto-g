package com.gtog.solver.equity;

import com.gtog.solver.card.HandClass;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Heads-up all-in equity of every hand class against every other (row against column), with card removal. Also gives
 * how many combo pairs of two classes can be dealt together, which weights the class matchups.
 *
 * <p>Saved as a CSV file: comment lines starting with {@code #}, a header row of hand names, then one row per hand
 * class in hand-ID order with the equities to six decimals.
 */
public final class EquityTable {

    private static final String HEADER = """
            # GTO-G heads-up all-in preflop equity, hand class against hand class, card removal included.
            # Row and column order: the hand IDs 1-169 of Poker/HandGrid.ts. Value: equity of the row hand, ties count half.
            # Exact: every board of every matchup. Regenerate with: java -jar target/gtog-solver.jar equity
            """;

    private final double[][] equity;
    private final int[][] pairs;

    EquityTable(double[][] equity) {
        if (equity.length != HandClass.COUNT) {
            throw new IllegalArgumentException("An equity table has " + HandClass.COUNT + " rows");
        }
        this.equity = equity;
        this.pairs = comboPairs();
    }

    /** The equity of the hand with index {@code a} against the hand with index {@code b} (indexes 0–168). */
    public double equity(int a, int b) {
        return equity[a][b];
    }

    /** How many combo pairs of the two classes share no card (36 for AA against KK, 6 for AA against AA). */
    public int comboPairs(int a, int b) {
        return pairs[a][b];
    }

    public void save(Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        List<HandClass> hands = HandClass.all();
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.write("hand");
            for (HandClass hand : hands) {
                writer.write("," + hand.name());
            }
            writer.newLine();
            for (HandClass row : hands) {
                writer.write(row.name());
                for (HandClass col : hands) {
                    writer.write(String.format(Locale.ROOT, ",%.6f", equity[row.index()][col.index()]));
                }
                writer.newLine();
            }
        }
    }

    public static EquityTable load(Path file) throws IOException {
        List<String> rows = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .toList();
        List<HandClass> hands = HandClass.all();
        if (rows.size() != HandClass.COUNT + 1) {
            throw new IOException(file + ": expected a header and " + HandClass.COUNT + " rows, found " + rows.size());
        }
        double[][] equity = new double[HandClass.COUNT][HandClass.COUNT];
        for (int row = 0; row < HandClass.COUNT; row++) {
            String[] cells = rows.get(row + 1).split(",");
            String expected = hands.get(row).name();
            if (cells.length != HandClass.COUNT + 1 || !cells[0].equals(expected)) {
                throw new IOException(file + ": row " + (row + 1) + " should be " + expected + " with 169 values");
            }
            for (int col = 0; col < HandClass.COUNT; col++) {
                equity[row][col] = Double.parseDouble(cells[col + 1]);
            }
        }
        return new EquityTable(equity);
    }

    private static int[][] comboPairs() {
        List<HandClass> hands = HandClass.all();
        int[][] counts = new int[HandClass.COUNT][HandClass.COUNT];
        for (HandClass a : hands) {
            for (HandClass b : hands) {
                int count = 0;
                for (int[] comboA : a.combos()) {
                    for (int[] comboB : b.combos()) {
                        count += HeadsUpEquity.overlaps(comboA, comboB) ? 0 : 1;
                    }
                }
                counts[a.index()][b.index()] = count;
            }
        }
        return counts;
    }
}
