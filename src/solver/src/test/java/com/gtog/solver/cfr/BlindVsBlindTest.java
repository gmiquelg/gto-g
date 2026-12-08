package com.gtog.solver.cfr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.cfr.Solver.Exploitability;
import com.gtog.solver.equity.EquityTable;
import com.gtog.solver.game.Action;
import com.gtog.solver.game.Format;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.GameTree.Decision;
import com.gtog.solver.game.StandardMenu;
import com.gtog.solver.game.TableState;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Phase 3: the cash 100 BB blind game (everyone else folded) with limps, 3-bets, 4-bets and 5-bet all-ins. */
class BlindVsBlindTest {

    private static GameTree tree;
    private static Exploitability result;

    @BeforeAll
    static void solve() throws IOException {
        EquityTable table = EquityTable.load(Path.of(System.getProperty("gtog.solver.data", "data"), "hu-equity.csv"));
        Format cash = Format.byCode("cash-6max-100bb");
        TableState state = cash.start();
        while (state.actor() < 4) {
            state = state.after(Action.fold());
        }
        tree = GameTree.build(state, StandardMenu.of(cash));
        Solver solver = new Solver(tree, new TerminalValues(table, Realization.v2(), null));
        result = solver.solve(0.1, 4000, 200, check -> {});
    }

    private static Decision spot(String path) {
        return tree.decisions().stream()
                .filter(decision -> decision.path().equals("LJ:F HJ:F CO:F BTN:F" + path))
                .findFirst()
                .orElseThrow();
    }

    private static double frequency(Decision decision, String hand, Action action) {
        int index = decision.actions().indexOf(action);
        return decision.averageStrategy()[
                HandClass.parse(hand).index() * decision.actions().size() + index];
    }

    @Test
    void convergesBelowTheTarget() {
        assertThat(result.nashConv()).isLessThan(0.1);
        assertThat(result.evs()[4] + result.evs()[5]).isCloseTo(0, within(1e-9));
    }

    @Test
    void theTreeHasTheConfirmedSizes() {
        // No all-in before the 4-bet in cash.
        assertThat(spot("").actions()).containsExactly(Action.fold(), Action.call(1), Action.raise(3.5));
        assertThat(spot(" SB:C").actions()).containsExactly(Action.check(), Action.raise(4));
        assertThat(spot(" SB:R3.5 BB:R10.5").actions())
                .containsExactly(Action.fold(), Action.call(10.5), Action.raise(28));
        assertThat(spot(" SB:R3.5 BB:R10.5 SB:R28").actions()).contains(Action.allIn(100));
    }

    @Test
    void strongHandsNeverFoldAndTheWorstNeverRaise() {
        Decision first = spot("");
        assertThat(frequency(first, "AA", Action.fold())).isLessThan(0.01);
        assertThat(frequency(first, "KK", Action.fold())).isLessThan(0.01);
        assertThat(frequency(first, "72o", Action.raise(3.5))).isLessThan(0.01);
        Decision facingRaise = spot(" SB:R3.5");
        assertThat(frequency(facingRaise, "AA", Action.fold())).isLessThan(0.01);
        // The BB closes the action getting a good price: it defends most hands against a 3.5 BB raise.
        double defend = 0;
        for (HandClass hand : HandClass.all()) {
            defend += hand.comboCount() * (1 - frequency(facingRaise, hand.name(), Action.fold()));
        }
        assertThat(defend / HandClass.TOTAL_COMBOS).isGreaterThan(0.45);
    }
}
