package com.gtog.solver.game;

import java.util.ArrayList;
import java.util.List;

/**
 * The trees that open (solver task, section 3): one size per action, set by the situation and the {@link SizeProfile}.
 *
 * <ul>
 *   <li>First in: fold or open; the SB can also limp and raises its own size.
 *   <li>After an SB limp the BB checks or isolates.
 *   <li>Facing the first raise: fold, call or 3-bet. A player who has put no chips in by choice (the blinds
 *       included) calls only if the format's {@link ColdCalls} rule allows it (everyone, in every stored solve). The size depends on who raised and where the player sits: the SB
 *       against the BB's isolation, the BB against the SB, in position, or from the blinds; plus one open per player
 *       who called (a squeeze).
 *   <li>Facing a 3-bet: fold, call or 4-bet (in position, out of position, or cold).
 *   <li>Facing a 4-bet: fold, call or the 5-bet all-in. Facing an all-in: fold or call.
 *   <li>All-in is offered whenever it raises; a size that is not a legal raise is left out (the all-in covers it).
 *   <li>At most {@code maxPlayers} players see the flop or the showdown: once that many have matched the bet (all-in
 *       players included), the others can fold or raise but not call. A raise starts the count again. Pots are
 *       three-way only up to the 3-bet ({@code multiwayRaises} raises); from the 4-bet on, at most two players (decided
 *       by Miquel on 2026-12-06: 3-way 4-bet pots made the 9-max trees too big to solve, and they are rare in play).
 * </ul>
 */
public record StandardMenu(SizeProfile sizes, int maxPlayers, int multiwayRaises, ColdCalls coldCalls)
        implements ActionMenu {

    public static StandardMenu of(Format format) {
        return new StandardMenu(SizeProfile.of(format), 3, 2, ColdCalls.of(format));
    }

    @Override
    public List<Action> actions(TableState state) {
        List<Action> actions = new ArrayList<>();
        int seat = state.actor();
        int smallBlind = state.players() - 2;
        int bigBlind = state.players() - 1;

        if (state.toCall() == 0) {
            // The BB after an SB limp.
            actions.add(Action.check());
            addRaise(actions, state, sizes.isolation());
            addAllIn(actions, state);
            return actions;
        }

        actions.add(Action.fold());
        boolean facingAllIn = state.anyAllIn();
        boolean canCall = state.matchedCount() < (state.raises() <= multiwayRaises ? maxPlayers : 2);
        if (state.raises() == 0) {
            if (seat == smallBlind) {
                actions.add(Action.call(state.callTotal()));
                addRaise(actions, state, sizes.smallBlindRaise());
            } else {
                addRaise(actions, state, sizes.open());
            }
        } else {
            boolean cold = state.raises() == 1 && !state.hasVoluntary(seat);
            if (canCall && (!cold || coldCalls.allows(seat, state.players()))) {
                actions.add(Action.call(state.callTotal()));
            }
            if (!facingAllIn) {
                addRaise(actions, state, reraiseSize(state, seat, smallBlind, bigBlind));
            }
        }
        if (!facingAllIn) {
            addAllIn(actions, state);
        }
        return actions;
    }

    /**
     * The size of a 3-bet or 4-bet in this spot, rounded to 0.5 BB, or 0 when only the all-in raises. The fixed sizes
     * (opens, the SB raise, the isolation) are used as confirmed, such as the 2.2 BB tournament open.
     */
    private double reraiseSize(TableState state, int seat, int smallBlind, int bigBlind) {
        double bet = state.currentBet();
        int raiser = state.lastRaiser();
        if (state.raises() == 1) {
            if (raiser == bigBlind && seat == smallBlind) {
                return SizeProfile.round(sizes.smallBlindVsIsolation() * bet);
            }
            if (raiser == smallBlind && seat == bigBlind) {
                return SizeProfile.round(sizes.bigBlindVsSmallBlind() * bet);
            }
            double ratio = state.inPositionOn(seat, raiser)
                    ? sizes.threeBetInPosition()
                    : seat == bigBlind ? sizes.threeBetBigBlind() : sizes.threeBetOutOfPosition();
            if (ratio == 0) {
                return 0;
            }
            // A squeeze adds one open for every player who called the raise.
            return SizeProfile.round(ratio * bet + sizes.open() * state.callersSinceRaise());
        }
        if (state.raises() == 2) {
            if (!state.hasVoluntary(seat)) {
                // Cold: facing an open and a 3-bet without having put chips in by choice (blinds included).
                return SizeProfile.round(sizes.coldFourBet() * bet);
            }
            return SizeProfile.round(
                    (state.inPositionOn(seat, raiser) ? sizes.fourBetInPosition() : sizes.fourBetOutOfPosition())
                            * bet);
        }
        return 0;
    }

    private static void addRaise(List<Action> actions, TableState state, double size) {
        if (size <= 0) {
            return;
        }
        if (size < state.limitOfActor() && size >= state.minRaiseTotal()) {
            actions.add(Action.raise(size));
        }
    }

    /**
     * Whether a player can go all-in instead of opening, 3-betting, squeezing or 4-betting. Not in cash (decided by
     * Miquel on 2026-12-08): the reference solutions never use those 100 BB all-ins, and with them the solver jammed
     * where they call or 4-bet, which spoiled every line after a 3-bet. The all-in stays when no raise is offered, and
     * from the 4-bet on.
     */
    public boolean earlyAllIns() {
        return sizes != SizeProfile.CASH_100;
    }

    private void addAllIn(List<Action> actions, TableState state) {
        if (!earlyAllIns()
                && state.raises() < 3
                && actions.stream().anyMatch(action -> action.kind() == Action.Kind.RAISE)) {
            return;
        }
        if (state.allInTotal() > state.currentBet()) {
            actions.add(Action.allIn(state.allInTotal()));
        }
    }
}
