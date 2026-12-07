package com.gtog.solver.game;

import java.util.Arrays;
import java.util.List;

/**
 * Preflop betting replayed step by step, with the same rules as the backend's {@code PreflopState} (which checks the
 * exported spots): blinds 0.5 and 1 BB, a big-blind ante paid by the BB on top of its blind (dead money), equal
 * stacks, totals in BB. Amounts are multiples of 0.5 BB, so doubles hold them exactly.
 */
public final class TableState {

    private static final double SMALL_BLIND = 0.5;
    private static final double BIG_BLIND = 1;

    private final List<String> positions;
    private final double ante;
    private final double[] limit;
    private final double[] putIn;
    private final boolean[] folded;
    private final boolean[] allIn;
    private final boolean[] acted;
    /** Put chips in by choice: called, raised or went all-in (posting a blind does not count). */
    private final boolean[] voluntary;

    private double currentBet;
    private double minRaise;
    private int next;
    /** How many raises so far (an open or an isolation raise is the first; an all-in that raises counts). */
    private int raises;
    /** The seat that made the first raise (the opener), the last raise, or -1. */
    private int opener = -1;

    private int lastRaiser = -1;
    /** Players who called the current bet since the last raise (or limped, before any raise). */
    private int callersSinceRaise;

    private final StringBuilder path;

    private TableState(List<String> positions, double stack, double ante) {
        int players = positions.size();
        this.positions = List.copyOf(positions);
        this.ante = ante;
        this.limit = new double[players];
        this.putIn = new double[players];
        this.folded = new boolean[players];
        this.allIn = new boolean[players];
        this.acted = new boolean[players];
        this.voluntary = new boolean[players];
        Arrays.fill(limit, stack);
        limit[players - 1] = stack - ante;
        putIn[players - 2] = SMALL_BLIND;
        putIn[players - 1] = BIG_BLIND;
        this.currentBet = BIG_BLIND;
        this.minRaise = BIG_BLIND;
        this.next = 0;
        this.path = new StringBuilder();
    }

    private TableState(TableState other) {
        this.positions = other.positions;
        this.ante = other.ante;
        this.limit = other.limit;
        this.putIn = other.putIn.clone();
        this.folded = other.folded.clone();
        this.allIn = other.allIn.clone();
        this.acted = other.acted.clone();
        this.voluntary = other.voluntary.clone();
        this.currentBet = other.currentBet;
        this.minRaise = other.minRaise;
        this.next = other.next;
        this.raises = other.raises;
        this.opener = other.opener;
        this.lastRaiser = other.lastRaiser;
        this.callersSinceRaise = other.callersSinceRaise;
        this.path = new StringBuilder(other.path);
    }

    /** A new hand; {@code positions} are in action order and end with SB and BB. Two players (SB, BB) are allowed. */
    public static TableState start(List<String> positions, double stack, double ante) {
        if (positions.size() < 2) {
            throw new IllegalArgumentException("A table needs at least two positions");
        }
        return new TableState(positions, stack, ante);
    }

    public int players() {
        return positions.size();
    }

    public String position(int seat) {
        return positions.get(seat);
    }

    /** The seat to act, or -1 when the betting is over. */
    public int actor() {
        return next;
    }

    public boolean over() {
        return next < 0;
    }

    public double pot() {
        double pot = ante;
        for (double amount : putIn) {
            pot += amount;
        }
        return pot;
    }

    public double ante() {
        return ante;
    }

    public double toCall() {
        return callTotal() - putIn[next];
    }

    public double callTotal() {
        return Math.min(currentBet, limit[next]);
    }

    public double allInTotal() {
        return limit[next];
    }

    public double currentBet() {
        return currentBet;
    }

    /** The smallest total a raise may go to. */
    public double minRaiseTotal() {
        return currentBet + minRaise;
    }

    /** The most the player to act can put in: its stack (less the ante for the BB). */
    public double limitOfActor() {
        return limit[next];
    }

    public double putIn(int seat) {
        return putIn[seat];
    }

    /** What the seat can still put in: its stack less what it has put in (the BB's ante is already out). */
    public double behind(int seat) {
        return limit[seat] - putIn[seat];
    }

    public int raises() {
        return raises;
    }

    public int opener() {
        return opener;
    }

    public int lastRaiser() {
        return lastRaiser;
    }

    public int callersSinceRaise() {
        return callersSinceRaise;
    }

    /**
     * Postflop order of a seat: the blinds act first (SB 0, BB 1), then the others in seat order. Heads-up the SB is
     * the button and acts last.
     */
    public int postflopOrder(int seat) {
        int players = positions.size();
        if (players == 2) {
            return seat == 0 ? 1 : 0;
        }
        return seat >= players - 2 ? seat - (players - 2) : seat + 2;
    }

    /** True when {@code seat} acts after {@code other} on every postflop street. */
    public boolean inPositionOn(int seat, int other) {
        return postflopOrder(seat) > postflopOrder(other);
    }

    public boolean folded(int seat) {
        return folded[seat];
    }

    public boolean allIn(int seat) {
        return allIn[seat];
    }

    public boolean anyAllIn() {
        for (boolean value : allIn) {
            if (value) return true;
        }
        return false;
    }

    /** How many players put chips in by choice. */
    public int voluntaryCount() {
        int count = 0;
        for (boolean value : voluntary) {
            count += value ? 1 : 0;
        }
        return count;
    }

    /**
     * How many other players have matched the current bet (or are all-in): with the actor's call, the players who
     * would see the flop or the showdown if everyone left folded.
     */
    public int matchedCount() {
        int count = 0;
        for (int seat = 0; seat < folded.length; seat++) {
            if (seat != actor() && !folded[seat] && (allIn[seat] || putIn(seat) == currentBet())) {
                count++;
            }
        }
        return count;
    }

    public boolean hasVoluntary(int seat) {
        return voluntary[seat];
    }

    /** True when nobody has put chips in by choice yet (first in). */
    public boolean unopened() {
        return voluntaryCount() == 0;
    }

    public int inHand() {
        int count = 0;
        for (boolean value : folded) {
            count += value ? 0 : 1;
        }
        return count;
    }

    /** The action path so far, in the backend's notation ({@code LJ:F HJ:R2.5}). */
    public String path() {
        return path.toString();
    }

    public TableState copy() {
        return new TableState(this);
    }

    /** A new state after the player to act takes {@code action}; this state is unchanged. */
    public TableState after(Action action) {
        TableState copy = copy();
        copy.apply(action);
        return copy;
    }

    private void apply(Action action) {
        if (next < 0) {
            throw new IllegalStateException("the betting is over");
        }
        int player = next;
        boolean facingBet = toCall() > 0;
        switch (action.kind()) {
            case FOLD -> {
                require(facingBet, "folding is only allowed when facing a bet");
                folded[player] = true;
            }
            case CHECK -> require(!facingBet, "checking is not allowed when facing a bet");
            case CALL -> {
                require(facingBet, "calling needs a bet to call");
                putIn[player] = callTotal();
                allIn[player] = putIn[player] == limit[player];
                voluntary[player] = true;
                callersSinceRaise++;
            }
            case RAISE -> {
                double raiseTo = action.total();
                require(raiseTo < limit[player], "a raise to the whole stack is an all-in");
                require(raiseTo - currentBet >= minRaise, "a raise must be at least to " + (currentBet + minRaise));
                raiseBy(player, raiseTo);
                voluntary[player] = true;
            }
            case ALLIN -> {
                require(limit[player] > currentBet, "an all-in that does not raise is a call");
                double increment = limit[player] - currentBet;
                if (increment >= minRaise) {
                    raiseBy(player, limit[player]);
                } else {
                    // A short all-in raises the bet but is not a full raise; it still counts as a raise level.
                    raises++;
                    lastRaiser = player;
                    callersSinceRaise = 0;
                    currentBet = limit[player];
                    putIn[player] = limit[player];
                }
                allIn[player] = true;
                voluntary[player] = true;
            }
        }
        acted[player] = true;
        if (!path.isEmpty()) {
            path.append(' ');
        }
        path.append(positions.get(player)).append(':').append(action.letter());
        next = nextToAct(player);
    }

    private void raiseBy(int player, double total) {
        minRaise = total - currentBet;
        currentBet = total;
        putIn[player] = total;
        Arrays.fill(acted, false);
        raises++;
        if (opener < 0) {
            opener = player;
        }
        lastRaiser = player;
        callersSinceRaise = 0;
    }

    private int nextToAct(int player) {
        int players = positions.size();
        if (inHand() < 2) {
            return -1;
        }
        for (int offset = 1; offset <= players; offset++) {
            int candidate = (player + offset) % players;
            if (folded[candidate] || allIn[candidate]) {
                continue;
            }
            boolean mustAct = !acted[candidate] || putIn[candidate] < currentBet;
            if (mustAct && !(onlyOneCanAct() && putIn[candidate] >= currentBet)) {
                return candidate;
            }
        }
        return -1;
    }

    private boolean onlyOneCanAct() {
        int canAct = 0;
        for (int index = 0; index < positions.size(); index++) {
            canAct += folded[index] || allIn[index] ? 0 : 1;
        }
        return canAct == 1;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
