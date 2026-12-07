package com.gtog.solver.game;

import java.util.List;

/**
 * The choices a tree offers the player to act, in stored order (fold, check, call, raises by size, all-in). Returning
 * only a fold means the player has no real decision: the tree folds them without a spot.
 */
public interface ActionMenu {

    List<Action> actions(TableState state);
}
