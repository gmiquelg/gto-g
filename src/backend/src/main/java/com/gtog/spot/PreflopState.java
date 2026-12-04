package com.gtog.spot;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * Preflop betting replayed step by step: who acts next, the pot, what each player has put in, and which actions are
 * legal. Blinds 0.5 and 1 BB; the ante is a big-blind ante paid by the BB on top of the blind (dead money). Every
 * player starts with the same stack. Amounts are totals in BB put in during the hand.
 */
final class PreflopState {

    private static final BigDecimal SMALL_BLIND = new BigDecimal("0.5");
    private static final BigDecimal BIG_BLIND = BigDecimal.ONE;

    private final List<String> positions;
    private final BigDecimal ante;
    /** The most each player can put in: the stack, less the ante for the BB. */
    private final BigDecimal[] limit;

    private final BigDecimal[] putIn;
    private final boolean[] folded;
    private final boolean[] allIn;
    /** Acted since the last full raise; a player who has not must still act. */
    private final boolean[] acted;

    private BigDecimal currentBet;
    /** The smallest raise increment allowed (the last full raise, at least 1 BB). */
    private BigDecimal minRaise;
    /** Index of the player to act, or -1 when the betting is over. */
    private int next;

    private PreflopState(List<String> positions, BigDecimal stack, BigDecimal ante) {
        int players = positions.size();
        this.positions = List.copyOf(positions);
        this.ante = ante;
        this.limit = new BigDecimal[players];
        this.putIn = new BigDecimal[players];
        this.folded = new boolean[players];
        this.allIn = new boolean[players];
        this.acted = new boolean[players];
        Arrays.fill(limit, stack);
        Arrays.fill(putIn, BigDecimal.ZERO);
        limit[players - 1] = stack.subtract(ante);
        putIn[players - 2] = SMALL_BLIND;
        putIn[players - 1] = BIG_BLIND;
        this.currentBet = BIG_BLIND;
        this.minRaise = BIG_BLIND;
        this.next = 0;
    }

    private PreflopState(PreflopState other) {
        this.positions = other.positions;
        this.ante = other.ante;
        this.limit = other.limit;
        this.putIn = other.putIn.clone();
        this.folded = other.folded.clone();
        this.allIn = other.allIn.clone();
        this.acted = other.acted.clone();
        this.currentBet = other.currentBet;
        this.minRaise = other.minRaise;
        this.next = other.next;
    }

    /** A new hand. {@code positions} are in action order, ending with SB and BB. */
    static PreflopState start(List<String> positions, BigDecimal stack, BigDecimal ante) {
        if (positions.size() < 3) {
            throw new IllegalArgumentException("A table needs at least three positions");
        }
        return new PreflopState(positions, stack, ante);
    }

    /** Replays {@code steps} from the start of a hand; an {@link IllegalArgumentException} names the first bad step. */
    static PreflopState replay(List<String> positions, BigDecimal stack, BigDecimal ante, List<SpotPath.Step> steps) {
        PreflopState state = start(positions, stack, ante);
        for (SpotPath.Step step : steps) {
            if (!step.position().equals(state.actor())) {
                throw new IllegalArgumentException("Step '" + step + "': " + describeTurn(state));
            }
            try {
                state.apply(step.kind(), step.raiseTo());
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Step '" + step + "': " + exception.getMessage());
            }
        }
        return state;
    }

    PreflopState copy() {
        return new PreflopState(this);
    }

    /** The position to act, or null when the betting is over. */
    String actor() {
        return next < 0 ? null : positions.get(next);
    }

    BigDecimal pot() {
        return Arrays.stream(putIn).reduce(ante, BigDecimal::add);
    }

    /** What the player to act must add to call. */
    BigDecimal toCall() {
        return callTotal().subtract(putIn[next]);
    }

    /** The total the player to act has in after calling (less than the bet when it puts them all in). */
    BigDecimal callTotal() {
        return currentBet.min(limit[next]);
    }

    /** The total the player to act has in after going all-in. */
    BigDecimal allInTotal() {
        return limit[next];
    }

    /**
     * Applies the action of the player to act. {@code raiseTo} is the total for a raise and ignored otherwise.
     * Throws an {@link IllegalArgumentException} saying why the action is not allowed.
     */
    void apply(ActionKind kind, BigDecimal raiseTo) {
        if (next < 0) {
            throw new IllegalArgumentException("the betting is over");
        }
        int player = next;
        boolean facingBet = toCall().signum() > 0;
        switch (kind) {
            case FOLD -> {
                require(facingBet, "folding is only allowed when facing a bet");
                folded[player] = true;
            }
            case CHECK -> require(!facingBet, "checking is not allowed when facing a bet");
            case CALL -> {
                require(facingBet, "calling needs a bet to call");
                putIn[player] = callTotal();
                allIn[player] = putIn[player].compareTo(limit[player]) == 0;
            }
            case RAISE -> {
                require(raiseTo != null, "a raise needs a size");
                require(raiseTo.compareTo(limit[player]) < 0, "a raise to the whole stack is an all-in");
                require(
                        raiseTo.subtract(currentBet).compareTo(minRaise) >= 0,
                        "a raise must be at least to " + SpotPath.format(currentBet.add(minRaise)) + " BB");
                raiseBy(player, raiseTo);
            }
            case ALLIN -> {
                require(limit[player].compareTo(currentBet) > 0, "an all-in that does not raise is a call");
                BigDecimal increment = limit[player].subtract(currentBet);
                if (increment.compareTo(minRaise) >= 0) {
                    raiseBy(player, limit[player]);
                } else {
                    // A short all-in raise does not reopen the betting for those who already acted.
                    currentBet = limit[player];
                    putIn[player] = limit[player];
                }
                allIn[player] = true;
            }
        }
        acted[player] = true;
        next = nextToAct(player);
    }

    private void raiseBy(int player, BigDecimal total) {
        minRaise = total.subtract(currentBet);
        currentBet = total;
        putIn[player] = total;
        Arrays.fill(acted, false);
    }

    /** The next player who still has a decision after {@code player}, or -1 when the betting is over. */
    private int nextToAct(int player) {
        int players = positions.size();
        int inHand = 0;
        for (boolean out : folded) {
            inHand += out ? 0 : 1;
        }
        if (inHand < 2) {
            return -1;
        }
        for (int offset = 1; offset <= players; offset++) {
            int candidate = (player + offset) % players;
            if (folded[candidate] || allIn[candidate]) {
                continue;
            }
            boolean mustAct = !acted[candidate] || putIn[candidate].compareTo(currentBet) < 0;
            if (mustAct && !(onlyOneCanAct() && putIn[candidate].compareTo(currentBet) >= 0)) {
                return candidate;
            }
        }
        return -1;
    }

    /** True when every other player still in the hand is all-in, so there is nobody left to bet against. */
    private boolean onlyOneCanAct() {
        int canAct = 0;
        for (int index = 0; index < positions.size(); index++) {
            canAct += folded[index] || allIn[index] ? 0 : 1;
        }
        return canAct == 1;
    }

    private static String describeTurn(PreflopState state) {
        return state.actor() == null ? "the betting is already over" : state.actor() + " is to act";
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
