package com.gtog.solver.cfr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.equity.EquityTable;
import com.gtog.solver.equity.ThreeWayEquity;
import com.gtog.solver.game.Action;
import com.gtog.solver.game.Format;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.GameTree.Terminal;
import com.gtog.solver.game.StandardMenu;
import com.gtog.solver.game.TableState;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Phase 4: pots of three players, at the flop (realization v3) and all-in. */
class ThreeWayTerminalTest {

    private static final int N = HandClass.COUNT;
    private static TerminalValues values;

    @BeforeAll
    static void load() throws IOException {
        EquityTable table = EquityTable.load(Path.of(System.getProperty("gtog.solver.data", "data"), "hu-equity.csv"));
        // Few deals per triple keep the test fast; the three equities of a triple still add up to 1.
        values = new TerminalValues(table, Realization.v3(), ThreeWayEquity.compute(4, 11, done -> {}));
    }

    /** The terminal reached when the BB calls after {@code path} (cash 6-max), everyone else having folded. */
    private static Terminal bigBlindCalls(String... path) {
        Format cash = Format.byCode("cash-6max-100bb");
        TableState state = cash.start();
        for (String step : path) {
            String position = step.substring(0, step.indexOf(':'));
            while (!state.position(state.actor()).equals(position)) {
                state = state.after(Action.fold());
            }
            char kind = step.charAt(step.indexOf(':') + 1);
            state = state.after(
                    switch (kind) {
                        case 'C' -> Action.call(state.callTotal());
                        case 'A' -> Action.allIn(state.allInTotal());
                        default -> Action.raise(Double.parseDouble(step.substring(step.indexOf(':') + 2)));
                    });
        }
        GameTree tree = GameTree.build(state, StandardMenu.of(cash));
        return tree.terminals().stream()
                .filter(terminal -> terminal.path().endsWith("BB:C"))
                .findFirst()
                .orElseThrow();
    }

    /** Sum over the players in of every hand's value, weighted by how often the player holds it. */
    private static double chipsCreated(Terminal terminal, double[][] reach) {
        double sum = 0;
        for (int seat : terminal.activeSeats()) {
            double[] value = values.values(terminal, seat, reach);
            for (int hand = 0; hand < N; hand++) {
                sum += values.prior()[hand] * reach[seat][hand] * value[hand];
            }
        }
        return sum;
    }

    private static double[][] randomReach(long seed) {
        Random random = new Random(seed);
        double[][] reach = new double[6][N];
        for (double[] row : reach) {
            Arrays.fill(row, 1);
        }
        for (int seat : new int[] {0, 4, 5}) {
            for (int hand = 0; hand < N; hand++) {
                // Some hands never get here, as in a solved range.
                reach[seat][hand] = random.nextDouble() < 0.3 ? 0 : random.nextDouble();
            }
        }
        return reach;
    }

    @Test
    void aThreeWayFlopSharesOutExactlyThePot() {
        Terminal flop = bigBlindCalls("LJ:R2.5", "SB:C");
        assertThat(flop.kind()).isEqualTo(Terminal.Kind.FLOP);
        assertThat(flop.activeSeats()).containsExactly(0, 4, 5);
        // Post-flop the SB acts first, then the BB, and the LJ last.
        assertThat(flop.postflopRank(4)).isZero();
        assertThat(flop.postflopRank(5)).isEqualTo(1);
        assertThat(flop.postflopRank(0)).isEqualTo(2);
        for (long seed = 1; seed <= 3; seed++) {
            assertThat(chipsCreated(flop, randomReach(seed))).isCloseTo(0, within(1e-9));
        }
    }

    @Test
    void aThreeWayAllInSharesOutExactlyThePot() {
        Terminal showdown = bigBlindCalls("LJ:A", "SB:C");
        assertThat(showdown.kind()).isEqualTo(Terminal.Kind.SHOWDOWN);
        // A 300 BB pot through tables stored as floats: equal to well under a millionth of a BB.
        assertThat(chipsCreated(showdown, randomReach(4))).isCloseTo(0, within(1e-6));
    }

    @Test
    void theLastToActWinsMoreOfTheFlopThanRawEquity() {
        Terminal flop = bigBlindCalls("LJ:R2.5", "SB:C");
        double[][] uniform = new double[6][N];
        for (double[] row : uniform) {
            Arrays.fill(row, 1);
        }
        int hand = HandClass.parse("JTs").index();
        // Against two random hands, the in-position LJ gets more than the SB, which acts first.
        double inPosition = values.values(flop, 0, uniform)[hand];
        double outOfPosition = values.values(flop, 4, uniform)[hand];
        assertThat(inPosition).isGreaterThan(outOfPosition);
    }
}
