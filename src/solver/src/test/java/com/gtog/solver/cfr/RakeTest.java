package com.gtog.solver.cfr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.equity.EquityTable;
import com.gtog.solver.game.Format;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.PushFoldMenu;
import com.gtog.solver.game.Rake;
import com.gtog.solver.game.TableState;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class RakeTest {

    @Test
    void takesItsShareOfThePotUpToTheCap() {
        assertThat(Rake.CASH.kept(6)).isCloseTo(5.7, within(1e-12));
        assertThat(Rake.CASH.kept(20)).isCloseTo(19.4, within(1e-12));
        assertThat(Rake.NONE.kept(20)).isEqualTo(20);
        assertThat(Rake.of(Format.byCode("cash-6max-100bb"))).isEqualTo(Rake.CASH);
        assertThat(Rake.of(Format.byCode("mtt-6max-100bb"))).isEqualTo(Rake.NONE);
        assertThat(Rake.CASH.toString()).isEqualTo("rake 5 % up to 0.6 BB");
    }

    @Test
    void comesOutOfThePotsThatReachTheFlopOnly() throws IOException {
        // Heads-up push/fold: a called shove is a 20 BB showdown, which pays the 0.6 BB cap; a fold is not raked. The
        // players' values add up to minus the rake times how often the shove is called.
        EquityTable table = EquityTable.load(Path.of(System.getProperty("gtog.solver.data", "data"), "hu-equity.csv"));
        GameTree tree = GameTree.build(TableState.start(List.of("SB", "BB"), 10, 0), new PushFoldMenu(false, 2));
        Solver unraked = new Solver(tree, new TerminalValues(table, Realization.v1(), null));
        Solver.Exploitability free = unraked.solve(0.05, 500, 100, check -> {});
        assertThat(free.evs()[0] + free.evs()[1]).isCloseTo(0, within(1e-9));

        GameTree rakedTree = GameTree.build(TableState.start(List.of("SB", "BB"), 10, 0), new PushFoldMenu(false, 2));
        Solver raked = new Solver(rakedTree, new TerminalValues(table, Realization.v1(), null, Rake.CASH));
        Solver.Exploitability paid = raked.solve(0.05, 500, 100, check -> {});
        double shove = share(rakedTree.decisions().get(0), 1);
        double call = share(rakedTree.decisions().get(1), 1);
        assertThat(paid.evs()[0] + paid.evs()[1]).isCloseTo(-0.6 * shove * call, within(0.015));
        assertThat(paid.evs()[0] + paid.evs()[1]).isLessThan(0);
    }

    /** How often a spot takes an action, over all hands (the BB's spot: over the hands that face it). */
    private static double share(GameTree.Decision decision, int action) {
        double[] strategy = decision.averageStrategy();
        int actions = decision.actions().size();
        double sum = 0;
        for (com.gtog.solver.card.HandClass hand : com.gtog.solver.card.HandClass.all()) {
            sum += hand.comboCount() * strategy[hand.index() * actions + action];
        }
        return sum / com.gtog.solver.card.HandClass.TOTAL_COMBOS;
    }
}
