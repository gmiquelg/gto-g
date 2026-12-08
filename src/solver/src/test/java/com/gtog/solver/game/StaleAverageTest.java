package com.gtog.solver.game;

import static org.assertj.core.api.Assertions.assertThat;

import com.gtog.solver.game.GameTree.Decision;
import org.junit.jupiter.api.Test;

/** A hand that almost never reaches a spot gets its current strategy there, not the stale average. */
class StaleAverageTest {

    @Test
    void handsBelowTheStaleSumUseTheirRegrets() {
        Format cash = Format.byCode("cash-6max-100bb");
        Decision decision =
                GameTree.build(cash.start(), StandardMenu.of(cash)).decisions().getFirst();
        int actions = decision.actions().size();
        // Hand 0 reached the spot often and raised. Hand 1 barely reached it, in the first iterations, where it
        // folded; its regrets now say raise. Hand 2 has no positive regret: it takes its least bad action.
        decision.strategySums()[1] = 50;
        decision.strategySums()[actions] = 0.001;
        decision.regrets()[actions + 1] = 3;
        decision.regrets()[2 * actions] = -5;
        decision.regrets()[2 * actions + 1] = -1;
        decision.regrets()[2 * actions + 2] = -4;
        decision.staleBelow(1);

        double[] average = decision.averageStrategy();
        assertThat(average[1]).isEqualTo(1);
        assertThat(average[actions + 1]).isEqualTo(1);
        assertThat(average[2 * actions + 1]).isEqualTo(1);

        // After loading a saved solve nothing is stale: the averages are read back as they were.
        decision.staleBelow(0);
        assertThat(decision.averageStrategy()[actions]).isEqualTo(1);
    }
}
