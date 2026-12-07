package com.gtog.solver.cfr;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.GameTree.Decision;
import com.gtog.solver.game.GameTree.Node;
import com.gtog.solver.game.GameTree.Terminal;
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
    /** The exploration of the iteration being run: {@link #exploration} or 0. */
    private double activeExploration;

    private int iterations;

    public Solver(GameTree tree, TerminalValues values) {
        this(tree, values, 0);
    }

    public Solver(GameTree tree, TerminalValues values, double exploration) {
        this.tree = tree;
        this.values = values;
        this.current = new double[tree.decisions().size()][];
        this.exploration = exploration;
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
        }
        int t = ++iterations;
        activeExploration = t % EXPLORE_EVERY == 0 ? exploration : 0;
        double strategyWeight = Math.pow(t / (t + 1.0), GAMMA);
        IntStream.range(0, tree.players()).parallel().forEach(player -> train(tree.root(), player, initialReach()));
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

    /** Counterfactual values of {@code player}'s hands at {@code node}, updating its regrets and strategy sums. */
    private double[] train(Node node, int player, double[][] reach) {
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
                if (next == null) {
                    // No value flows through, but the player's average strategy is weighted by its own reach only:
                    // its spots below still count this iteration, or their averages lean towards the iterations
                    // where the opponent took the action (and a best response exploits that).
                    accumulate(decision.child(action), player, reach[player]);
                    continue;
                }
                double[] child = train(decision.child(action), player, next);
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
            childValues[action] = train(decision.child(action), player, next);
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
                sums[h * actions + action] += own[h] * strategy[h * actions + action];
            }
        }
        return result;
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
