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

    /** Each later first-in position opens at least this much more than the one before it. */
    static final double OPEN_STEP = 0.01;
    /** Players in position facing the first open of the hand 3-bet at least this share of their hands. */
    static final double MIN_IN_POSITION_THREE_BET = 0.02;
    /** In any spot, reached or not, facing at most a 3-bet, an all-in of 50 BB or more takes at most this share. */
    static final double MAX_DEEP_JAM = 0.05;

    private static final double DEEP_JAM_BB = 50;

    private Validation() {}

    /**
     * The acceptance checks of the full solves, each line starting with PASS or FAIL: the opens widen position by
     * position, the players in position 3-bet the first open, and no spot jams deep stacks wide before a 4-bet.
     */
    static List<String> checks(GameTree tree) {
        List<String> lines = new ArrayList<>();
        String first = tree.position(0);
        List<String> opens = new ArrayList<>();
        List<String> narrow = new ArrayList<>();
        double previous = -1;
        boolean widening = true;
        List<String> jams = new ArrayList<>();
        int deepSpots = 0;
        for (MigrationWriter.Spot spot : MigrationWriter.spots(tree, 0)) {
            String actor = tree.position(spot.decision().seat());
            List<String> moves = Arrays.stream(spot.decision().path().split(" "))
                    .filter(step -> !step.isEmpty() && !step.endsWith(":F"))
                    .toList();
            long raises = moves.stream()
                    .filter(step -> step.contains(":R") || step.contains(":A"))
                    .count();
            boolean facingAllIn = moves.stream().anyMatch(step -> step.contains(":A"));
            boolean blind = actor.equals("SB") || actor.equals("BB");
            if (moves.isEmpty() && !blind && spot.reach() >= MIN_REACH) {
                double raised = raisedShare(spot);
                widening &= raised >= previous + OPEN_STEP;
                previous = raised;
                opens.add(String.format(Locale.ROOT, "%s %.1f %%", actor, raised * 100));
            }
            if (moves.size() == 1 && moves.getFirst().startsWith(first + ":R") && !blind) {
                double raised = raisedShare(spot);
                if (raised < MIN_IN_POSITION_THREE_BET) {
                    narrow.add(String.format(Locale.ROOT, "%s %.1f %%", actor, raised * 100));
                }
            }
            boolean deep = spot.decision().actions().stream()
                    .anyMatch(action -> action.kind() == Action.Kind.ALLIN && action.total() >= DEEP_JAM_BB);
            if (deep && raises <= 2 && !facingAllIn) {
                deepSpots++;
                double jam = share(spot, Action.Kind.ALLIN);
                if (jam > MAX_DEEP_JAM) {
                    jams.add(String.format(
                            Locale.ROOT, "'%s' %s %.1f %%", spot.decision().path(), actor, jam * 100));
                }
            }
        }
        lines.add((widening ? "PASS" : "FAIL") + " opens widen by at least " + Math.round(OPEN_STEP * 100)
                + " point per position: " + String.join(", ", opens));
        lines.add((narrow.isEmpty() ? "PASS" : "FAIL") + " in position 3-bet against the " + first + " open at least "
                + Math.round(MIN_IN_POSITION_THREE_BET * 100) + " %" + (narrow.isEmpty() ? "" : ": " + narrow));
        lines.add((jams.isEmpty() ? "PASS" : "FAIL") + " deep all-ins at most " + Math.round(MAX_DEEP_JAM * 100)
                + " % before a 4-bet: " + jams.size() + " of " + deepSpots + " spots above"
                + (jams.isEmpty() ? "" : ", e.g. " + jams.subList(0, Math.min(3, jams.size()))));
        return lines;
    }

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
