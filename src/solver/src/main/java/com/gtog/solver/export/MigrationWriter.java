package com.gtog.solver.export;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.game.Action;
import com.gtog.solver.game.Amounts;
import com.gtog.solver.game.Format;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.GameTree.Decision;
import com.gtog.solver.game.GameTree.Node;
import com.gtog.solver.game.GameTree.Terminal;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Writes a solved format as a Flyway data migration for the backend's {@code db/seed}: it replaces the format's
 * spots, marks the format as solved, and stores every spot reached at least {@code minReach} of the time with its
 * choices and its average strategy in tenths of a percent (each hand sums to exactly 1000).
 */
public final class MigrationWriter {

    private static final int N = HandClass.COUNT;

    private MigrationWriter() {}

    /** A spot to store: where it is, how often it is reached, and its strategy in tenths of a percent. */
    public record Spot(Decision decision, String actor, double reach, int[][] tenths) {}

    /** The spots of the tree reached at least {@code minReach} of the time, in tree order (parents first). */
    public static List<Spot> spots(GameTree tree, double minReach) {
        double[] prior = new double[N];
        for (HandClass hand : HandClass.all()) {
            prior[hand.index()] = hand.comboCount() / (double) HandClass.TOTAL_COMBOS;
        }
        double[][] reach = new double[tree.players()][N];
        for (double[] row : reach) {
            Arrays.fill(row, 1);
        }
        List<Spot> spots = new ArrayList<>();
        collect(tree, tree.root(), reach, prior, minReach, spots);
        return spots;
    }

    private static void collect(
            GameTree tree, Node node, double[][] reach, double[] prior, double minReach, List<Spot> out) {
        if (node instanceof Terminal) {
            return;
        }
        Decision decision = (Decision) node;
        double probability = 1;
        for (double[] seatReach : reach) {
            double sum = 0;
            for (int h = 0; h < N; h++) {
                sum += prior[h] * seatReach[h];
            }
            probability *= sum;
        }
        if (probability < minReach) {
            return;
        }
        double[] average = decision.averageStrategy();
        int actions = decision.actions().size();
        out.add(new Spot(decision, tree.position(decision.seat()), probability, tenths(average, actions)));
        for (int action = 0; action < actions; action++) {
            double[][] next = reach.clone();
            double[] own = new double[N];
            for (int h = 0; h < N; h++) {
                own[h] = reach[decision.seat()][h] * average[h * actions + action];
            }
            next[decision.seat()] = own;
            collect(tree, decision.child(action), next, prior, minReach, out);
        }
    }

    /** Rounds each hand's frequencies to tenths of a percent summing to 1000 (largest remainders get the rest). */
    static int[][] tenths(double[] strategy, int actions) {
        int[][] result = new int[N][actions];
        for (int h = 0; h < N; h++) {
            double[] exact = new double[actions];
            int total = 0;
            for (int action = 0; action < actions; action++) {
                exact[action] = strategy[h * actions + action] * 1000;
                result[h][action] = (int) Math.floor(exact[action]);
                total += result[h][action];
            }
            while (total < 1000) {
                int best = 0;
                double bestRemainder = -1;
                for (int action = 0; action < actions; action++) {
                    double remainder = exact[action] - result[h][action];
                    if (remainder > bestRemainder) {
                        bestRemainder = remainder;
                        best = action;
                    }
                }
                result[h][best]++;
                exact[best] = result[h][best];
                total++;
            }
        }
        return result;
    }

    /**
     * Writes the migration file; {@code summary} lines go into its header comment. It refuses to replace a file that
     * exists: a database may have applied it, and Flyway then rejects the changed checksum and the app does not start.
     */
    public static void write(Path file, Format format, List<Spot> spots, List<String> summary) throws IOException {
        if (Files.exists(file)) {
            throw new IOException(file + " exists (a database may have applied it): write a new version number"
                    + " instead, or delete the file first if no database has applied it");
        }
        StringBuilder sql = new StringBuilder();
        sql.append("-- Solved default ranges of ").append(format.code()).append(", written by the GTO-G solver.\n");
        sql.append("-- Do not edit: re-run the solver and add a new migration instead.\n");
        for (String line : summary) {
            sql.append("-- ").append(line).append('\n');
        }
        String code = quote(format.code());
        sql.append("\nDELETE FROM spots WHERE format_id = (SELECT id FROM formats WHERE code = ")
                .append(code)
                .append(");\n");
        sql.append("UPDATE formats SET source = 'solved' WHERE code = ")
                .append(code)
                .append(";\n");
        for (Spot spot : spots) {
            Decision decision = spot.decision();
            String path = quote(decision.path());
            sql.append(
                            "\nINSERT INTO spots (format_id, path, actor_position_id, pot_bb, to_call_bb, reach, strategy)\n")
                    .append("SELECT f.id, ")
                    .append(path)
                    .append(", p.id, ")
                    .append(Amounts.format(decision.pot()))
                    .append(", ")
                    .append(Amounts.format(decision.toCall()))
                    .append(", ")
                    .append(String.format(java.util.Locale.ROOT, "%.6f", Math.min(1, spot.reach())))
                    .append(", CAST('")
                    .append(json(spot.tenths()))
                    .append("' AS JSON)\nFROM formats f JOIN positions p ON p.table_size = f.table_size AND p.name = ")
                    .append(quote(spot.actor()))
                    .append("\nWHERE f.code = ")
                    .append(code)
                    .append(";\n");
            sql.append("INSERT INTO spot_actions (spot_id, action_order, kind, size_bb)\n")
                    .append("SELECT s.id, v.action_order, v.kind, v.size_bb\n")
                    .append("FROM spots s JOIN formats f ON f.id = s.format_id\nCROSS JOIN (VALUES ");
            List<Action> actions = decision.actions();
            for (int index = 0; index < actions.size(); index++) {
                Action action = actions.get(index);
                sql.append(index == 0 ? "" : ", ")
                        .append("ROW(")
                        .append(index)
                        .append(", '")
                        .append(action.kind().value())
                        .append("', ")
                        .append(action.size() == null ? "NULL" : Amounts.format(action.size()))
                        .append(')');
            }
            sql.append(") AS v (action_order, kind, size_bb)\nWHERE f.code = ")
                    .append(code)
                    .append(" AND s.path = ")
                    .append(path)
                    .append(";\n");
        }
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, sql, StandardCharsets.UTF_8);
    }

    private static String json(int[][] tenths) {
        StringBuilder json = new StringBuilder("[");
        for (int h = 0; h < tenths.length; h++) {
            json.append(h == 0 ? "[" : ",[");
            for (int action = 0; action < tenths[h].length; action++) {
                json.append(action == 0 ? "" : ",").append(tenths[h][action]);
            }
            json.append(']');
        }
        return json.append(']').toString();
    }

    private static String quote(String text) {
        return "'" + text.replace("'", "''") + "'";
    }
}
