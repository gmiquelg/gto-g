package com.gtog.solver.cfr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.cfr.Solver.Exploitability;
import com.gtog.solver.equity.EquityTable;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.GameTree.Decision;
import com.gtog.solver.game.PushFoldMenu;
import com.gtog.solver.game.TableState;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Heads-up push/fold at 10 BB without ante: a two-player game, so CFR converges to the Nash equilibrium, which is
 * published (SB shoves about 58 % of hands, the BB calls about 37 %).
 */
class HeadsUpPushFoldTest {

    private static Solver solver;
    private static Exploitability result;

    @BeforeAll
    static void solve() throws IOException {
        EquityTable table = EquityTable.load(Path.of(System.getProperty("gtog.solver.data", "data"), "hu-equity.csv"));
        TerminalValues values = new TerminalValues(table, Realization.v1(), null);
        GameTree tree = GameTree.build(TableState.start(List.of("SB", "BB"), 10, 0), new PushFoldMenu(false, 2));
        solver = new Solver(tree, values);
        result = solver.solve(0.01, 2000, 100, check -> {});
    }

    private static double share(Decision decision, int action) {
        double[] strategy = decision.averageStrategy();
        int actions = decision.actions().size();
        double sum = 0;
        for (HandClass hand : HandClass.all()) {
            sum += hand.comboCount() * strategy[hand.index() * actions + action];
        }
        return sum / HandClass.TOTAL_COMBOS;
    }

    private static double frequency(Decision decision, String hand, int action) {
        return decision.averageStrategy()[
                HandClass.parse(hand).index() * decision.actions().size() + action];
    }

    @Test
    void convergesToAnEquilibrium() {
        assertThat(result.nashConv()).isLessThan(0.01);
        // Chips are only moved between the two players.
        assertThat(result.evs()[0] + result.evs()[1]).isCloseTo(0, within(1e-9));
    }

    @Test
    void offPathTrainingKeepsTheEquilibrium() throws IOException {
        // The imagined passes only update the spots behind rare actions; the values above stay exact, so a game with
        // a known equilibrium still reaches it.
        EquityTable table = EquityTable.load(Path.of(System.getProperty("gtog.solver.data", "data"), "hu-equity.csv"));
        GameTree tree = GameTree.build(TableState.start(List.of("SB", "BB"), 10, 0), new PushFoldMenu(false, 2));
        Solver trained = new Solver(tree, new TerminalValues(table, Realization.v1(), null), 0, 0.01);
        assertThat(trained.solve(0.01, 2000, 100, check -> {}).nashConv()).isLessThan(0.01);
        assertThat(share(tree.decisions().get(0), 1)).isCloseTo(0.58, within(0.03));
        assertThat(share(tree.decisions().get(1), 1)).isCloseTo(0.37, within(0.03));
    }

    @Test
    void matchesThePublishedRanges() {
        Decision smallBlind = solver.tree().decisions().get(0);
        Decision bigBlind = solver.tree().decisions().get(1);
        assertThat(smallBlind.path()).isEmpty();
        assertThat(bigBlind.path()).isEqualTo("SB:A");

        assertThat(share(smallBlind, 1)).isCloseTo(0.58, within(0.03));
        assertThat(share(bigBlind, 1)).isCloseTo(0.37, within(0.03));
        for (String hand : List.of("AA", "22", "A2o", "K5s")) {
            assertThat(frequency(smallBlind, hand, 1)).as(hand).isGreaterThan(0.99);
        }
        for (String hand : List.of("32o", "72o", "82o")) {
            assertThat(frequency(smallBlind, hand, 1)).as(hand).isLessThan(0.01);
        }
        for (String hand : List.of("AA", "22", "A7o", "KTs")) {
            assertThat(frequency(bigBlind, hand, 1)).as(hand).isGreaterThan(0.99);
        }
        for (String hand : List.of("72o", "J4o", "93s")) {
            assertThat(frequency(bigBlind, hand, 1)).as(hand).isLessThan(0.01);
        }
    }
}
