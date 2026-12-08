package com.gtog.solver.game;

import com.gtog.solver.card.HandClass;
import java.util.ArrayList;
import java.util.List;

/**
 * The preflop tree of a format: decision nodes (one per spot, with a strategy for the 169 hands) and terminal nodes
 * where the hand ends. Built from a starting {@link TableState} and an {@link ActionMenu}.
 */
public final class GameTree {

    private final Node root;
    private final int players;
    private final List<String> positions;
    private final List<Decision> decisions = new ArrayList<>();
    private final List<Terminal> terminals = new ArrayList<>();

    private GameTree(TableState start, ActionMenu menu) {
        this.players = start.players();
        List<String> names = new ArrayList<>();
        for (int seat = 0; seat < players; seat++) {
            names.add(start.position(seat));
        }
        this.positions = List.copyOf(names);
        this.root = grow(start, menu);
    }

    public static GameTree build(TableState start, ActionMenu menu) {
        return new GameTree(start, menu);
    }

    public Node root() {
        return root;
    }

    public int players() {
        return players;
    }

    public String position(int seat) {
        return positions.get(seat);
    }

    public List<Decision> decisions() {
        return decisions;
    }

    public List<Terminal> terminals() {
        return terminals;
    }

    private Node grow(TableState state, ActionMenu menu) {
        if (state.over()) {
            Terminal terminal = Terminal.of(state);
            terminals.add(terminal);
            return terminal;
        }
        List<Action> actions = menu.actions(state);
        if (actions.size() == 1 && actions.getFirst().kind() == Action.Kind.FOLD) {
            return grow(state.after(actions.getFirst()), menu);
        }
        Decision decision = new Decision(decisions.size(), state, actions);
        decisions.add(decision);
        for (int index = 0; index < actions.size(); index++) {
            decision.children[index] = grow(state.after(actions.get(index)), menu);
        }
        return decision;
    }

    /** A node of the tree. */
    public abstract static sealed class Node permits Decision, Terminal {}

    /** A spot: the seat to act, its choices, and the solver's regrets and strategy sums for the 169 hands. */
    public static final class Decision extends Node {

        private final int id;
        private final int seat;
        private final String path;
        private final double pot;
        private final double toCall;
        /** What the seat to act has put in so far, its ante included (the BB's ante, dead money). */
        private final double ownPutIn;

        private final List<Action> actions;
        private final Node[] children;
        /** Per hand and action, at {@code hand * actions + action}. */
        final double[] regret;

        final double[] strategySum;

        /**
         * Below this strategy sum a hand's average is stale (set by the solver; 0 after loading a saved solve): the
         * hand almost never reaches the spot, so its average still holds the play of the first iterations.
         */
        private double staleBelow;

        Decision(int id, TableState state, List<Action> actions) {
            this.id = id;
            this.seat = state.actor();
            this.path = state.path();
            this.pot = state.pot();
            this.toCall = state.toCall();
            this.ownPutIn = state.putIn(seat) + (seat == state.players() - 1 ? state.ante() : 0);
            this.actions = List.copyOf(actions);
            this.children = new Node[actions.size()];
            this.regret = new double[HandClass.COUNT * actions.size()];
            this.strategySum = new double[HandClass.COUNT * actions.size()];
        }

        public int id() {
            return id;
        }

        public int seat() {
            return seat;
        }

        public String path() {
            return path;
        }

        public double pot() {
            return pot;
        }

        public double toCall() {
            return toCall;
        }

        /** What the seat to act has put in so far, its ante included. */
        public double ownPutIn() {
            return ownPutIn;
        }

        public List<Action> actions() {
            return actions;
        }

        public Node child(int action) {
            return children[action];
        }

        public double[] regrets() {
            return regret;
        }

        public double[] strategySums() {
            return strategySum;
        }

        /** Set by the solver: see {@link #averageStrategy}. */
        public void staleBelow(double sum) {
            this.staleBelow = sum;
        }

        /**
         * The average strategy (what the solver outputs): per hand and action, summing to 1 per hand. A hand whose
         * strategy sum is below {@link #staleBelow} gets its current strategy instead (regret matching, or its best
         * action when no regret is positive): it reaches the spot so rarely that its average is still the play of the
         * first iterations, which made the lines a player never takes look worse than they are.
         */
        public double[] averageStrategy() {
            int count = actions.size();
            double[] average = new double[strategySum.length];
            for (int hand = 0; hand < HandClass.COUNT; hand++) {
                double total = 0;
                for (int action = 0; action < count; action++) {
                    total += strategySum[hand * count + action];
                }
                if (total < staleBelow) {
                    current(hand, average);
                    continue;
                }
                for (int action = 0; action < count; action++) {
                    average[hand * count + action] =
                            total > 0 ? strategySum[hand * count + action] / total : 1.0 / count;
                }
            }
            return average;
        }

        private void current(int hand, double[] into) {
            int count = actions.size();
            double positive = 0;
            int best = 0;
            for (int action = 0; action < count; action++) {
                positive += Math.max(0, regret[hand * count + action]);
                if (regret[hand * count + action] > regret[hand * count + best]) best = action;
            }
            for (int action = 0; action < count; action++) {
                into[hand * count + action] =
                        positive > 0 ? Math.max(0, regret[hand * count + action]) / positive : action == best ? 1 : 0;
            }
        }

        @Override
        public String toString() {
            return "'" + path + "' (" + actions + ")";
        }
    }

    /** Where the hand ends: everyone else folded, an all-in showdown, or a pot that goes to the flop. */
    public static final class Terminal extends Node {

        public enum Kind {
            FOLDED_TO_WINNER,
            SHOWDOWN,
            FLOP
        }

        private final Kind kind;
        private final double[] putIn;
        private final boolean[] active;
        private final double ante;
        private final String path;
        /** The smallest stack left behind among the active players, for the stack-to-pot ratio of a flop. */
        private final double effectiveBehind;

        private final int inPositionSeat;
        /** Each seat's place in the post-flop order among the active seats (0 acts first), or -1 when folded. */
        private final int[] postflopRank;
        /** The seat that made the last raise, the preflop aggressor; -1 when nobody raised. */
        private final int aggressor;

        private Terminal(
                Kind kind,
                double[] putIn,
                boolean[] active,
                double ante,
                String path,
                double effectiveBehind,
                int inPositionSeat,
                int[] postflopRank,
                int aggressor) {
            this.kind = kind;
            this.putIn = putIn;
            this.active = active;
            this.ante = ante;
            this.path = path;
            this.effectiveBehind = effectiveBehind;
            this.inPositionSeat = inPositionSeat;
            this.postflopRank = postflopRank;
            this.aggressor = aggressor;
        }

        static Terminal of(TableState state) {
            int players = state.players();
            double[] putIn = new double[players];
            boolean[] active = new boolean[players];
            double behind = Double.MAX_VALUE;
            int inPosition = -1;
            for (int seat = 0; seat < players; seat++) {
                putIn[seat] = state.putIn(seat);
                active[seat] = !state.folded(seat);
                if (active[seat]) {
                    behind = Math.min(behind, state.behind(seat));
                    if (inPosition < 0 || state.inPositionOn(seat, inPosition)) {
                        inPosition = seat;
                    }
                }
            }
            int[] rank = new int[players];
            for (int seat = 0; seat < players; seat++) {
                rank[seat] = -1;
                if (!active[seat]) continue;
                rank[seat] = 0;
                for (int other = 0; other < players; other++) {
                    if (active[other] && state.inPositionOn(seat, other)) rank[seat]++;
                }
            }
            Kind kind = state.inHand() == 1 ? Kind.FOLDED_TO_WINNER : state.anyAllIn() ? Kind.SHOWDOWN : Kind.FLOP;
            return new Terminal(
                    kind, putIn, active, state.ante(), state.path(), behind, inPosition, rank, state.lastRaiser());
        }

        public Kind kind() {
            return kind;
        }

        public double putIn(int seat) {
            return putIn[seat];
        }

        public boolean active(int seat) {
            return active[seat];
        }

        public double ante() {
            return ante;
        }

        public double pot() {
            double pot = ante;
            for (double amount : putIn) {
                pot += amount;
            }
            return pot;
        }

        public String path() {
            return path;
        }

        public int[] activeSeats() {
            int count = 0;
            for (boolean value : active) {
                count += value ? 1 : 0;
            }
            int[] seats = new int[count];
            int index = 0;
            for (int seat = 0; seat < active.length; seat++) {
                if (active[seat]) {
                    seats[index++] = seat;
                }
            }
            return seats;
        }

        /**
         * The pots of a showdown, smallest contribution level first: each with its amount (dead money and the ante
         * included in the first) and the active seats that contest it. A pot with one seat is a refund.
         */
        public List<Pot> pots() {
            List<Double> levels = new ArrayList<>();
            for (int seat : activeSeats()) {
                if (!levels.contains(putIn[seat])) {
                    levels.add(putIn[seat]);
                }
            }
            levels.sort(Double::compare);
            List<Pot> pots = new ArrayList<>();
            double previous = 0;
            for (double level : levels) {
                double amount = pots.isEmpty() ? ante : 0;
                List<Integer> contestants = new ArrayList<>();
                for (int seat = 0; seat < putIn.length; seat++) {
                    amount += Math.max(0, Math.min(putIn[seat], level) - previous);
                    if (active[seat] && putIn[seat] >= level) {
                        contestants.add(seat);
                    }
                }
                pots.add(new Pot(
                        amount, contestants.stream().mapToInt(Integer::intValue).toArray()));
                previous = level;
            }
            return pots;
        }

        /** The seat that made the last raise preflop; -1 when nobody raised. */
        public int aggressor() {
            return aggressor;
        }

        /** In position after the flop: the active seat that acts last (blinds act first; heads-up the SB is last). */
        public int inPositionSeat() {
            return inPositionSeat;
        }

        /** The seat's place in the post-flop order among the active seats: 0 acts first; -1 when it folded. */
        public int postflopRank(int seat) {
            return postflopRank[seat];
        }

        /** Stack-to-pot ratio when the pot goes to the flop: the smallest stack behind over the pot. */
        public double stackToPot() {
            return effectiveBehind / pot();
        }

        @Override
        public String toString() {
            return kind + " '" + path + "'";
        }
    }

    /** A pot of a showdown and the seats that contest it. */
    public record Pot(double amount, int[] seats) {}
}
