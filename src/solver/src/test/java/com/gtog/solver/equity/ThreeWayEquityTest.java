package com.gtog.solver.equity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.card.HandClass;
import java.util.BitSet;
import org.junit.jupiter.api.Test;

class ThreeWayEquityTest {

    @Test
    void indexesEverySortedTripleOnce() {
        int n = HandClass.COUNT;
        BitSet seen = new BitSet(ThreeWayEquity.tripleCount());
        for (int a = 0; a < n; a++) {
            for (int b = a; b < n; b++) {
                for (int c = b; c < n; c++) {
                    int index = ThreeWayEquity.index(a, b, c);
                    assertThat(seen.get(index)).isFalse();
                    seen.set(index);
                }
            }
        }
        assertThat(seen.cardinality()).isEqualTo(ThreeWayEquity.tripleCount());
        assertThat(seen.nextClearBit(0)).isEqualTo(ThreeWayEquity.tripleCount());
    }

    @Test
    void simulatesKnownThreeWayMatchups() {
        int aces = HandClass.parse("AA").index();
        int kings = HandClass.parse("KK").index();
        int queens = HandClass.parse("QQ").index();
        double[] result = ThreeWayEquity.simulateTriple(aces, kings, queens, 200_000, 7);
        // AA vs KK vs QQ: about 66 %, 18 %, 16 %.
        assertThat(result[0]).isCloseTo(0.66, within(0.02));
        assertThat(result[1]).isCloseTo(0.18, within(0.02));
        assertThat(result[2]).isCloseTo(0.16, within(0.02));
        assertThat(result[0] + result[1] + result[2]).isCloseTo(1.0, within(1e-9));
        assertThat(result[3]).isEqualTo(6 * 6 * 6);
    }

    @Test
    void countsCombosWithCardRemoval() {
        int aces = HandClass.parse("AA").index();
        double[] result = ThreeWayEquity.simulateTriple(aces, aces, aces, 10, 1);
        assertThat(result[3]).isZero();
        int kings = HandClass.parse("KK").index();
        // Two players with aces use all four: 6 ordered pairs, then 6 KK combos.
        assertThat(ThreeWayEquity.simulateTriple(aces, aces, kings, 10, 1)[3]).isEqualTo(36);
    }
}
