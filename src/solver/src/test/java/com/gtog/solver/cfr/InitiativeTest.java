package com.gtog.solver.cfr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.equity.EquityTable;
import com.gtog.solver.game.Format;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.GameTree.Terminal;
import com.gtog.solver.game.Rake;
import com.gtog.solver.game.StandardMenu;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Realization 7: the preflop aggressor's initiative at heads-up flops. */
class InitiativeTest {

    private static final int N = HandClass.COUNT;
    private static EquityTable table;
    private static GameTree tree;

    @BeforeAll
    static void load() throws IOException {
        table = EquityTable.load(Path.of(System.getProperty("gtog.solver.data", "data"), "hu-equity.csv"));
        Format cash = Format.byCode("cash-6max-100bb");
        tree = GameTree.build(cash.start(), StandardMenu.of(cash));
    }

    private static Terminal terminal(String path) {
        return tree.terminals().stream()
                .filter(terminal -> terminal.path().equals(path))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void theAggressorIsTheLastRaiser() {
        assertThat(terminal("LJ:R2.5 HJ:F CO:F BTN:F SB:F BB:C").aggressor()).isZero();
        assertThat(terminal("LJ:F HJ:F CO:F BTN:R2.5 SB:F BB:R13.5 BTN:C").aggressor())
                .isEqualTo(5);
        assertThat(terminal("LJ:F HJ:F CO:F BTN:F SB:C BB:X").aggressor()).isEqualTo(-1);
    }

    @Test
    void itIsAboutFivePercentOfADeepPotFadedWhenShallow() {
        Realization v7 = Realization.v7();
        assertThat(v7.initiative(15)).isBetween(0.05, 0.06);
        assertThat(v7.initiative(3)).isBetween(0.015, 0.03);
        assertThat(v7.initiative(1.5)).isCloseTo(v7.initiative(3) / 2, within(1e-12));
        assertThat(v7.initiative(0)).isZero();
        assertThat(Realization.v6().initiative(15)).isZero();
    }

    @Test
    void theCallerPaysTheAggressorAndNoChipsAreMade() {
        Terminal flop = terminal("LJ:R2.5 HJ:F CO:F BTN:F SB:F BB:C");
        double[][] reach = randomReach(7);
        TerminalValues v7 = new TerminalValues(table, Realization.v7(), null, Rake.NONE);
        TerminalValues v6 = new TerminalValues(table, Realization.v6(), null, Rake.NONE);
        // The initiative moves chips from the caller to the opener: the two together win the same as without it.
        double together7 = weighted(v7, flop, 0, reach) + weighted(v7, flop, 5, reach);
        double together6 = weighted(v6, flop, 0, reach) + weighted(v6, flop, 5, reach);
        assertThat(together7).isCloseTo(together6, within(1e-9));
        assertThat(together7).isPositive();
    }

    private static double weighted(TerminalValues values, Terminal terminal, int seat, double[][] reach) {
        double[] value = values.values(terminal, seat, reach);
        double sum = 0;
        for (int hand = 0; hand < N; hand++) {
            sum += values.prior()[hand] * reach[seat][hand] * value[hand];
        }
        return sum;
    }

    private static double[][] randomReach(long seed) {
        Random random = new Random(seed);
        double[][] reach = new double[6][N];
        for (double[] row : reach) {
            Arrays.fill(row, 1);
        }
        for (int seat : new int[] {0, 5}) {
            for (int hand = 0; hand < N; hand++) {
                reach[seat][hand] = random.nextDouble() < 0.3 ? 0 : random.nextDouble();
            }
        }
        return reach;
    }
}
