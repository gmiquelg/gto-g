package com.gtog.solver.cfr;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.GameTree.Decision;
import com.gtog.solver.game.GameTree.Node;
import com.gtog.solver.game.GameTree.Terminal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * Discounted CFR (Brown and Sandholm; α = 1.5, β = 0, γ = 2) over the whole tree for all 169 hands at once. Every
 * iteration updates all players together from the same current strategies (one thread per player). The output is the
 * average strategy of each spot.
 *
 * <p>Quality is measured, not assumed: {@link #exploitability()} adds up how much each player would win by switching
 * to a best response against the others (NashConv), in BB per 100 hands. With two players this is the usual
 * exploitability; with more players CFR has no guarantee to converge, so the number is what tells.
 *
 * <p>{@code exploration} (ε, 0 by default and in every stored solve): on one iteration in {@link #EXPLORE_EVERY}, an
 * opponent's reach mixes its strategy with ε of a belief, (1 − ε) σ + ε b, where b holds the hands that would take
 * the action first ({@link #belief}). Without it a branch that no hand takes is skipped, so the spots behind it stop
 * learning and keep whatever they last played; that frozen play can make the branch look bad for ever (in the
 * tournament solves the players behind an HJ 3-bet nobody makes jam 100 BB with a third to a half of their hands, so
 * the HJ never 3-bets). Tried on mtt-6max-100bb, it made the solve cycle (NashConv down to about 2.6 BB/100, then up
 * to 22) instead of converging, so it is off. The measured NashConv always uses the real average strategies.
 *
 * <p>{@code offPathFloor} (φ, 0 = off): when an opponent takes an action with less than φ of the hands that reach its
 * spot, the subtree behind it is also trained against an imagined range: the hands that would take the action first
 * ({@link #belief}), holding φ of the reach. That pass only updates the regrets below; its values are thrown away, so
 * the values every spot above learns from stay exact and the real play is unchanged. The players behind a 3-bet nobody
 * makes then answer a plausible 3-bet range instead of keeping their first iterations' play, so the 3-bet is judged
 * against sensible answers.
 */
public final class Solver {

    private static final int N = HandClass.COUNT;
    private static final double ALPHA = 1.5;
    private static final double BETA = 0;
    private static final double GAMMA = 2;
    /** Exploration acts on one iteration in this many. */
    static final int EXPLORE_EVERY = 10;

    private final GameTree tree;
    private final TerminalValues values;
    private final double[][] current;
    private final double exploration;
    private final double offPathFloor;
    /** The regrets at the start of the iteration, read by {@link #belief} while the players train in parallel. */
    private final double[][] startRegrets;
    /** The exploration of the iteration being run: {@link #exploration} or 0. */
    private double activeExploration;

    private int iterations;
    /** The strategy sum of a hand that reaches a spot every iteration (the discounted sum of the iterations). */
    private double fullReachSum;
    /**
     * A hand whose own reach of a spot averages below this over the solve keeps its current strategy there instead of
     * its average ({@link Decision#averageStrategy}).
     */
    private static final double STALE_REACH = 1e-3;

    public Solver(GameTree tree, TerminalValues values) {
        this(tree, values, 0);
    }

    public Solver(GameTree tree, TerminalValues values, double exploration) {
        this(tree, values, exploration, 0);
    }

    public Solver(GameTree tree, TerminalValues values, double exploration, double offPathFloor) {
        this.tree = tree;
        this.values = values;
        this.current = new double[tree.decisions().size()][];
        this.exploration = exploration;
        this.offPathFloor = offPathFloor;
        this.startRegrets = new double[tree.decisions().size()][];
    }

    public int iterations() {
        return iterations;
    }

    public GameTree tree() {
        return tree;
    }

    /**
     * Runs until NashConv is at most {@code target} BB/100 (checked every {@code checkEvery} iterations) or {@code
     * maxIterations} are done. {@code report} receives each check.
     */
    public Exploitability solve(double target, int maxIterations, int checkEvery, Consumer<Exploitability> report) {
        Exploitability last = null;
        while (iterations < maxIterations) {
            iterate();
            if (iterations % checkEvery == 0 || iterations == maxIterations) {
                last = exploitability();
                report.accept(last);
                if (last.nashConv() <= target) {
                    break;
                }
            }
        }
        return last == null ? exploitability() : last;
    }

    /** One DCFR iteration for every player. */
    public void iterate() {
        for (Decision decision : tree.decisions()) {
            current[decision.id()] = regretMatching(decision);
            if (offPathFloor > 0) {
                startRegrets[decision.id()] = decision.regrets().clone();
            }
        }
        int t = ++iterations;
        activeExploration = t % EXPLORE_EVERY == 0 ? exploration : 0;
        double strategyWeight = Math.pow(t / (t + 1.0), GAMMA);
        fullReachSum = (fullReachSum + 1) * strategyWeight;
        IntStream.range(0, tree.players())
                .parallel()
                .forEach(player -> train(tree.root(), player, initialReach(), false));
        double positive = Math.pow(t, ALPHA) / (Math.pow(t, ALPHA) + 1);
        double negative = Math.pow(t, BETA) / (Math.pow(t, BETA) + 1);
        for (Decision decision : tree.decisions()) {
            double[] regret = decision.regrets();
            for (int index = 0; index < regret.length; index++) {
                regret[index] *= regret[index] > 0 ? positive : negative;
            }
            double[] sums = decision.strategySums();
            for (int index = 0; index < sums.length; index++) {
                sums[index] *= strategyWeight;
            }
            decision.staleBelow(STALE_REACH * fullReachSum);
        }
    }

    /** NashConv and each player's gain from a best response, under the average strategies. */
    public Exploitability exploitability() {
        double[][] average = new double[tree.decisions().size()][];
        for (Decision decision : tree.decisions()) {
            average[decision.id()] = decision.averageStrategy();
        }
        double[] gains = new double[tree.players()];
        double[] evs = new double[tree.players()];
        IntStream.range(0, tree.players()).parallel().forEach(player -> {
            double[] ev = evaluate(tree.root(), player, initialReach(), average, false);
            double[] best = evaluate(tree.root(), player, initialReach(), average, true);
            evs[player] = TerminalValues.dot(values.prior(), ev);
            gains[player] = TerminalValues.dot(values.prior(), best) - evs[player];
        });
        double nashConv = Arrays.stream(gains).sum() * 100;
        return new Exploitability(iterations, nashConv, gains, evs);
    }

    private double[][] initialReach() {
        double[][] reach = new double[tree.players()][N];
        for (double[] row : reach) {
            Arrays.fill(row, 1);
        }
        return reach;
    }

    /**
     * Counterfactual values of {@code player}'s hands at {@code node}, updating its regrets and, unless {@code
     * imagined} (a pass against an imagined range, see {@code offPathFloor}), its strategy sums.
     */
    private double[] train(Node node, int player, double[][] reach, boolean imagined) {
        if (node instanceof Terminal terminal) {
            return values.values(terminal, player, reach);
        }
        Decision decision = (Decision) node;
        double[] strategy = current[decision.id()];
        int actions = decision.actions().size();
        int seat = decision.seat();
        double[] result = new double[N];
        if (seat != player) {
            for (int action = 0; action < actions; action++) {
                double[][] next =
                        withReach(reach, seat, strategy, action, actions, activeExploration, decision.regrets());
                if (offPathFloor > 0 && trainOffPath(decision, action, player, reach, next, imagined) && imagined) {
                    // Inside an imagined pass the values are thrown away: one pass, with the real and the missing
                    // share together, is enough.
                    continue;
                }
                if (next == null) {
                    // No value flows through, but the player's average strategy is weighted by its own reach only:
                    // its spots below still count this iteration, or their averages lean towards the iterations
                    // where the opponent took the action (and a best response exploits that).
                    if (!imagined) {
                        accumulate(decision.child(action), player, reach[player]);
                    }
                    continue;
                }
                double[] child = train(decision.child(action), player, next, imagined);
                for (int h = 0; h < N; h++) result[h] += child[h];
            }
            return result;
        }
        // The player's own actions are never pruned: an action no hand takes now still needs its real value, or its
        // regret is measured against 0 and it can never come back. The values do not depend on the player's own reach.
        double[][] childValues = new double[actions][];
        for (int action = 0; action < actions; action++) {
            double[][] next = reach.clone();
            next[seat] = ownReach(reach[seat], strategy, action, actions);
            childValues[action] = train(decision.child(action), player, next, imagined);
        }
        double[] regret = decision.regrets();
        double[] sums = decision.strategySums();
        double[] own = reach[player];
        for (int h = 0; h < N; h++) {
            double value = 0;
            for (int action = 0; action < actions; action++) {
                value += strategy[h * actions + action] * childValues[action][h];
            }
            result[h] = value;
            for (int action = 0; action < actions; action++) {
                regret[h * actions + action] += childValues[action][h] - value;
                if (!imagined) {
                    sums[h * actions + action] += own[h] * strategy[h * actions + action];
                }
            }
        }
        return result;
    }

    /**
     * When the opponent at {@code decision} takes {@code action} with less than {@link #offPathFloor} of the hands that
     * reach it, trains {@code player}'s spots behind it against the missing share, held by the hands that would take
     * the action first. The values are thrown away. Inside an imagined pass the real share is trained with it. Returns
     * whether it trained.
     */
    private boolean trainOffPath(
            Decision decision, int action, int player, double[][] reach, double[][] next, boolean imagined) {
        int seat = decision.seat();
        double[] prior = values.prior();
        double before = TerminalValues.dot(prior, reach[seat]);
        double taken = next == null ? 0 : TerminalValues.dot(prior, next[seat]);
        double missing = offPathFloor * before - taken;
        if (before == 0 || missing <= 0) {
            return false;
        }
        double[] belief =
                belief(startRegrets[decision.id()], action, decision.actions().size());
        double[] range = new double[N];
        for (int h = 0; h < N; h++) {
            range[h] = reach[seat][h] * belief[h];
        }
        double mass = TerminalValues.dot(prior, range);
        if (mass == 0) {
            return false;
        }
        for (int h = 0; h < N; h++) {
            range[h] *= missing / mass;
            if (imagined && next != null) {
                range[h] += next[seat][h];
            }
        }
        double[][] imaginedReach = reach.clone();
        imaginedReach[seat] = range;
        train(decision.child(action), player, imaginedReach, true);
        return true;
    }

    /** Adds {@code player}'s current strategy, weighted by its own reach, to the strategy sums of its spots below. */
    private void accumulate(Node node, int player, double[] own) {
        if (!(node instanceof Decision decision)) {
            return;
        }
        int actions = decision.actions().size();
        if (decision.seat() != player) {
            for (int action = 0; action < actions; action++) {
                accumulate(decision.child(action), player, own);
            }
            return;
        }
        double[] strategy = current[decision.id()];
        double[] sums = decision.strategySums();
        for (int index = 0; index < sums.length; index++) {
            sums[index] += own[index / actions] * strategy[index];
        }
        for (int action = 0; action < actions; action++) {
            accumulate(decision.child(action), player, ownReach(own, strategy, action, actions));
        }
    }

    /**
     * Each hand's value of every action at {@code target} relative to folding (the first action), in BB per time the
     * hand is there: [action][hand], under the average strategies. The counterfactual values are divided by how often
     * the others get there, taken from the value of folding (what the player has put in, lost), so the player must
     * have put chips in; card removal is left out of that division.
     */
    public double[][] actionValues(Decision target) {
        double[][] average = new double[tree.decisions().size()][];
        for (Decision decision : tree.decisions()) {
            average[decision.id()] = decision.averageStrategy();
        }
        double[][][] captured = new double[2][][];
        capture(tree.root(), target.seat(), initialReach(), average, target, captured);
        double[][] children = captured[0];
        if (children == null) {
            throw new IllegalStateException("The spot is never reached: " + target.path());
        }
        // The weight of the opponents' hands at the spot, as a fold weighs them (without card removal): the values
        // are divided by it to be in BB per time the spot is played.
        double others = 1;
        for (int seat = 0; seat < captured[1].length; seat++) {
            if (seat != target.seat()) {
                others *= TerminalValues.dot(values.prior(), captured[1][seat]);
            }
        }
        double[][] result = new double[children.length][N];
        for (int h = 0; h < N; h++) {
            for (int action = 0; action < children.length; action++) {
                result[action][h] = others > 0 ? (children[action][h] - children[0][h]) / others : 0;
            }
        }
        return result;
    }

    /**
     * Where one hand's value of one action at {@code target} comes from: each terminal below the action, how often it
     * is reached (opponents' cards weighed without card removal) and what it adds to the action's value, in BB per time
     * the spot is played. Sorted by the size of what it adds.
     */
    public List<String> breakdown(Decision target, int action, int hand) {
        double[][] average = new double[tree.decisions().size()][];
        for (Decision decision : tree.decisions()) {
            average[decision.id()] = decision.averageStrategy();
        }
        double[][][] captured = new double[2][][];
        capture(tree.root(), target.seat(), initialReach(), average, target, captured);
        if (captured[1] == null) {
            throw new IllegalStateException("The spot is never reached: " + target.path());
        }
        double others = 1;
        for (int seat = 0; seat < captured[1].length; seat++) {
            if (seat != target.seat()) {
                others *= TerminalValues.dot(values.prior(), captured[1][seat]);
            }
        }
        List<double[]> rows = new ArrayList<>();
        List<String> paths = new ArrayList<>();
        walk(target.child(action), target.seat(), hand, 1, captured[1], average, others, rows, paths);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) order.add(i);
        order.sort((a, b) -> Double.compare(Math.abs(rows.get(b)[1]), Math.abs(rows.get(a)[1])));
        List<String> lines = new ArrayList<>();
        for (int i : order) {
            lines.add(String.format(
                    java.util.Locale.ROOT, "%8.4f %+8.4f  %s", rows.get(i)[0], rows.get(i)[1], paths.get(i)));
        }
        return lines;
    }

    private void walk(
            Node node,
            int player,
            int hand,
            double own,
            double[][] reach,
            double[][] average,
            double others,
            List<double[]> rows,
            List<String> paths) {
        if (own <= 0) return;
        if (node instanceof Terminal terminal) {
            double weight = own;
            for (int seat = 0; seat < reach.length; seat++) {
                if (seat != player) weight *= TerminalValues.dot(values.prior(), reach[seat]);
            }
            rows.add(new double[] {weight / others, own * values.values(terminal, player, reach)[hand] / others});
            paths.add(terminal.toString());
            return;
        }
        Decision decision = (Decision) node;
        double[] strategy = average[decision.id()];
        int actions = decision.actions().size();
        for (int action = 0; action < actions; action++) {
            if (decision.seat() == player) {
                walk(
                        decision.child(action),
                        player,
                        hand,
                        own * strategy[hand * actions + action],
                        reach,
                        average,
                        others,
                        rows,
                        paths);
            } else {
                double[][] next = withReach(reach, decision.seat(), strategy, action, actions, 0, null);
                if (next != null) walk(decision.child(action), player, hand, own, next, average, others, rows, paths);
            }
        }
    }

    /** {@link #evaluate} without best response, keeping the children's values at {@code target}. */
    private double[] capture(
            Node node, int player, double[][] reach, double[][] average, Decision target, double[][][] captured) {
        if (node instanceof Terminal terminal) {
            return values.values(terminal, player, reach);
        }
        Decision decision = (Decision) node;
        double[] strategy = average[decision.id()];
        int actions = decision.actions().size();
        int seat = decision.seat();
        double[] result = new double[N];
        if (seat != player) {
            for (int action = 0; action < actions; action++) {
                double[][] next = withReach(reach, seat, strategy, action, actions, 0, null);
                if (next == null) continue;
                double[] child = capture(decision.child(action), player, next, average, target, captured);
                for (int h = 0; h < N; h++) result[h] += child[h];
            }
            return result;
        }
        double[][] children = new double[actions][];
        for (int action = 0; action < actions; action++) {
            children[action] = capture(decision.child(action), player, reach, average, target, captured);
            for (int h = 0; h < N; h++) {
                result[h] += strategy[h * actions + action] * children[action][h];
            }
        }
        if (decision == target) {
            captured[0] = children;
            captured[1] = reach;
        }
        return result;
    }

    /** Values under the average strategies; with {@code bestResponse}, {@code player} picks its best action instead. */
    private double[] evaluate(Node node, int player, double[][] reach, double[][] average, boolean bestResponse) {
        if (node instanceof Terminal terminal) {
            return values.values(terminal, player, reach);
        }
        Decision decision = (Decision) node;
        double[] strategy = average[decision.id()];
        int actions = decision.actions().size();
        int seat = decision.seat();
        double[] result = new double[N];
        if (seat != player) {
            for (int action = 0; action < actions; action++) {
                double[][] next = withReach(reach, seat, strategy, action, actions, 0, null);
                if (next == null) continue;
                double[] child = evaluate(decision.child(action), player, next, average, bestResponse);
                for (int h = 0; h < N; h++) result[h] += child[h];
            }
            return result;
        }
        if (bestResponse) {
            Arrays.fill(result, Double.NEGATIVE_INFINITY);
        }
        for (int action = 0; action < actions; action++) {
            double[] child = evaluate(decision.child(action), player, reach, average, bestResponse);
            for (int h = 0; h < N; h++) {
                if (bestResponse) {
                    result[h] = Math.max(result[h], child[h]);
                } else {
                    result[h] += strategy[h * actions + action] * child[h];
                }
            }
        }
        return result;
    }

    /** The player's own reach after it takes {@code action}, used for its strategy sums further down. */
    private static double[] ownReach(double[] own, double[] strategy, int action, int actions) {
        double[] next = new double[N];
        for (int h = 0; h < N; h++) {
            next[h] = own[h] * strategy[h * actions + action];
        }
        return next;
    }

    /**
     * The reach after an opponent ({@code seat}) takes {@code action}, or null when no hand of the seat takes it. With
     * {@code exploration} the strategy is mixed with that much of a belief: the hands that would take the action
     * first, those whose regret for it is closest to their best action's ({@link #belief}).
     */
    private static double[][] withReach(
            double[][] reach,
            int seat,
            double[] strategy,
            int action,
            int actions,
            double exploration,
            double[] regret) {
        double[] own = reach[seat];
        double[] next = new double[N];
        boolean any = false;
        double[] belief = exploration > 0 ? belief(regret, action, actions) : null;
        for (int h = 0; h < N; h++) {
            double p = strategy[h * actions + action];
            next[h] = own[h] * (belief == null ? p : (1 - exploration) * p + exploration * belief[h]);
            any |= next[h] > 0;
        }
        if (!any) {
            return null;
        }
        double[][] copy = reach.clone();
        copy[seat] = next;
        return copy;
    }

    /**
     * How likely each hand is to take {@code action} if the player started to: 1 for the hands whose regret for it is
     * nearest their best action's, falling off exponentially over a twentieth of the spread of that gap. A uniform
     * belief made the players behind answer a random range (jamming wide over a 3-bet nobody makes), which kept the
     * action looking bad; this one shows them the hands that would really take it.
     */
    private static double[] belief(double[] regret, int action, int actions) {
        double[] gap = new double[N];
        double low = Double.POSITIVE_INFINITY;
        double high = Double.NEGATIVE_INFINITY;
        for (int h = 0; h < N; h++) {
            double best = Double.NEGATIVE_INFINITY;
            for (int other = 0; other < actions; other++) {
                best = Math.max(best, regret[h * actions + other]);
            }
            gap[h] = best - regret[h * actions + action];
            low = Math.min(low, gap[h]);
            high = Math.max(high, gap[h]);
        }
        double scale = Math.max(1e-12, (high - low) / 20);
        double[] belief = new double[N];
        for (int h = 0; h < N; h++) {
            belief[h] = Math.exp(-(gap[h] - low) / scale);
        }
        return belief;
    }

    private static double[] regretMatching(Decision decision) {
        int actions = decision.actions().size();
        double[] regret = decision.regrets();
        double[] strategy = new double[regret.length];
        for (int h = 0; h < N; h++) {
            double total = 0;
            for (int action = 0; action < actions; action++) {
                total += Math.max(0, regret[h * actions + action]);
            }
            for (int action = 0; action < actions; action++) {
                strategy[h * actions + action] =
                        total > 0 ? Math.max(0, regret[h * actions + action]) / total : 1.0 / actions;
            }
        }
        return strategy;
    }

    /** The decisions of the tree, for callers that read the solved strategies. */
    public List<Decision> decisions() {
        return tree.decisions();
    }

    /**
     * How far the average strategies are from an equilibrium after {@code iterations}: NashConv in BB/100, each
     * player's best-response gain and expected value in BB per hand.
     */
    public record Exploitability(int iterations, double nashConv, double[] gains, double[] evs) {}
}
