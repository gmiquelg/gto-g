package com.gtog.solver.equity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.card.Cards;
import com.gtog.solver.card.HandClass;
import org.junit.jupiter.api.Test;

class HeadsUpEquityTest {

    private static double combo(String a, String b) {
        return HeadsUpEquity.comboEquity(
                Cards.parse(a.substring(0, 2)),
                Cards.parse(a.substring(2)),
                Cards.parse(b.substring(0, 2)),
                Cards.parse(b.substring(2)));
    }

    private static double hands(String a, String b) {
        return HeadsUpEquity.classEquity(HandClass.parse(a), HandClass.parse(b));
    }

    @Test
    void matchesKnownMatchups() {
        assertThat(hands("AA", "KK")).isCloseTo(0.82, within(0.005));
        assertThat(hands("AKo", "QQ")).isCloseTo(0.43, within(0.01));
        assertThat(hands("AA", "72o")).isCloseTo(0.88, within(0.01));
        assertThat(hands("22", "AKo")).isCloseTo(0.525, within(0.01));
    }

    @Test
    void addsUpToOneFromBothSides() {
        assertThat(combo("AhKh", "QsQd") + combo("QsQd", "AhKh")).isCloseTo(1.0, within(1e-12));
        assertThat(hands("JTs", "88") + hands("88", "JTs")).isCloseTo(1.0, within(1e-12));
    }

    @Test
    void identicalHandsSplit() {
        assertThat(combo("AhKd", "AsKc")).isCloseTo(0.5, within(1e-12));
        assertThat(hands("AA", "AA")).isCloseTo(0.5, within(1e-12));
    }

    @Test
    void suitRenamingKeepsTheMatchup() {
        int key = HeadsUpEquity.canonical(Cards.parse("Ah"), Cards.parse("Kh"), Cards.parse("Qs"), Cards.parse("Qd"));
        int renamed =
                HeadsUpEquity.canonical(Cards.parse("Kc"), Cards.parse("Ac"), Cards.parse("Qh"), Cards.parse("Qs"));
        assertThat(renamed).isEqualTo(key);
        assertThat(HeadsUpEquity.distinctMatchupCount()).isBetween(40_000, 60_000);
    }
}
