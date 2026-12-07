package com.gtog.solver.game;

import java.util.ArrayList;
import java.util.List;

/**
 * The push/fold tree of the tournament formats below 12 BB (solver task, section 3): the first player in goes all-in
 * or folds; the SB may also limp, after which the BB checks or goes all-in and the SB calls or folds. Facing an
 * all-in, players call or fold, until {@code maxPlayers} players are in the pot; after that they can only fold.
 */
public record PushFoldMenu(boolean sbLimp, int maxPlayers) implements ActionMenu {

    /** The tree of the solver task: SB limp included, pots of up to three players. */
    public static PushFoldMenu standard() {
        return new PushFoldMenu(true, 3);
    }

    @Override
    public List<Action> actions(TableState state) {
        List<Action> actions = new ArrayList<>();
        int seat = state.actor();
        if (state.toCall() == 0) {
            // Only the BB after an SB limp.
            actions.add(Action.check());
            actions.add(Action.allIn(state.allInTotal()));
            return actions;
        }
        actions.add(Action.fold());
        if (state.unopened()) {
            boolean smallBlind = seat == state.players() - 2;
            if (sbLimp && smallBlind) {
                actions.add(Action.call(state.callTotal()));
            }
            actions.add(Action.allIn(state.allInTotal()));
        } else if (state.voluntaryCount() < maxPlayers) {
            actions.add(Action.call(state.callTotal()));
        }
        return actions;
    }
}
