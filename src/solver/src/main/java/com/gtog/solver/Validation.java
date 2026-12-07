package com.gtog.solver;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.export.MigrationWriter;
import com.gtog.solver.game.Action;
import com.gtog.solver.game.GameTree;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The numbers phase 4 checks against public charts: each position's first-in raises, how often the BB continues
 * against a single open from each position, and how often players 3-bet,
 * squeeze and cold 4-bet, as the share of hands that raise (all-in included), weighted by how often each spot is
 * reached. Only spots reached at least 0.1 % of the time count, and spots facing an all-in are left out: nobody can
 * raise there.
 */
final class Validation {

    /** Only the spots that are stored (decision 5): below that, a spot's strategy is noise. */
    private static final double MIN_REACH = 0.001;

    private Validation() {}

    static List<String> of(GameTree tree) {
        Map<String, double[]> firstIn = new LinkedHashMap<>();
        Map<String, Double> bigBlindDefends = new LinkedHashMap<>();
        double[] threeBet = new double[2];
        double[] squeeze = new double[2];
        double[] coldFourBet = new double[2];
        for (MigrationWriter.Spot spot : MigrationWriter.spots(tree, MIN_REACH)) {
            String actor = tree.position(spot.decision().seat());
            List<String> moves = Arrays.stream(spot.decision().path().split(" "))
                    .filter(step -> !step.isEmpty() && !step.endsWith(":F"))
                    .toList();
            long raises = moves.stream()
                    .filter(step -> step.contains(":R") || step.contains(":A"))
                    .count();
            long calls = moves.stream().filter(step -> step.contains(":C")).count();
            boolean actorIn = moves.stream().anyMatch(step -> step.startsWith(actor + ":"));
            // Facing an all-in nobody can raise: those spots are not raising opportunities.
            boolean facingAllIn = moves.stream().anyMatch(step -> step.contains(":A"));
            double raised = raisedShare(spot);
            if (actor.equals("BB") && raises == 1 && calls == 0 && !facingAllIn && moves.size() == 1) {
                // Everyone else folded to one open: how often the BB continues.
                String opener = moves.getFirst().substring(0, moves.getFirst().indexOf(':'));
                bigBlindDefends.put(opener, 1 - share(spot, Action.Kind.FOLD));
            }
            if (moves.isEmpty() && !actor.equals("BB")) {
                firstIn.put(actor, new double[] {raised, share(spot, Action.Kind.CALL)});
            } else if (facingAllIn) {
                continue;
            } else if (raises == 1 && calls == 0 && !actorIn) {
                add(threeBet, spot.reach(), raised);
            } else if (raises == 1 && calls > 0 && !actorIn) {
                add(squeeze, spot.reach(), raised);
            } else if (raises == 2 && !actorIn && !actor.equals("SB") && !actor.equals("BB")) {
                add(coldFourBet, spot.reach(), raised);
            }
        }
        List<String> lines = new ArrayList<>();
        StringBuilder opens = new StringBuilder("first-in raise:");
        firstIn.forEach((position, value) -> {
            opens.append(String.format(Locale.ROOT, " %s %.1f %%", position, value[0] * 100));
            if (value[1] > 0) {
                opens.append(String.format(Locale.ROOT, " (+ limp %.1f %%)", value[1] * 100));
            }
        });
        lines.add(opens.toString());
        StringBuilder defends = new StringBuilder("BB defends against one open:");
        bigBlindDefends.forEach(
                (opener, value) -> defends.append(String.format(Locale.ROOT, " %s %.1f %%", opener, value * 100)));
        lines.add(defends.toString());
        lines.add("3-bet " + percent(threeBet) + ", squeeze " + percent(squeeze) + ", cold 4-bet "
                + percent(coldFourBet) + " (averages over the spots reached at least 0.1 % of the time, by reach)");
        return lines;
    }

    private static void add(double[] sum, double weight, double value) {
        sum[0] += weight * value;
        sum[1] += weight;
    }

    private static String percent(double[] sum) {
        return sum[1] == 0 ? "–" : String.format(Locale.ROOT, "%.1f %%", sum[0] / sum[1] * 100);
    }

    private static double raisedShare(MigrationWriter.Spot spot) {
        return share(spot, Action.Kind.RAISE) + share(spot, Action.Kind.ALLIN);
    }

    /** The combo-weighted share of hands that take an action of {@code kind}. */
    private static double share(MigrationWriter.Spot spot, Action.Kind kind) {
        List<Action> actions = spot.decision().actions();
        double combos = 0;
        for (int action = 0; action < actions.size(); action++) {
            if (actions.get(action).kind() != kind) continue;
            for (HandClass hand : HandClass.all()) {
                combos += hand.comboCount() * spot.tenths()[hand.index()][action] / 1000.0;
            }
        }
        return combos / HandClass.TOTAL_COMBOS;
    }
}
