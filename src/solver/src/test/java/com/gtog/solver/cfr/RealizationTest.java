package com.gtog.solver.cfr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.card.HandClass;
import org.junit.jupiter.api.Test;

class RealizationTest {

    private static HandClass hand(String name) {
        return HandClass.parse(name);
    }

    @Test
    void versionOneKeepsThePushFoldShares() {
        Realization v1 = Realization.v1();
        assertThat(v1.share(0.5, hand("72o"), hand("AKs"), true, 20)).isEqualTo(v1.share(0.5, true));
        assertThat(v1.share(0.5, true)).isCloseTo(1.05 / (1.05 + 0.82), within(1e-12));
    }

    @Test
    void sharesOfBothPlayersAddUpToOne() {
        Realization v2 = Realization.v2();
        for (double spr : new double[] {0.5, 3, 12, 40}) {
            double ip = v2.share(0.55, hand("T9s"), hand("A4o"), true, spr);
            double oop = v2.share(0.45, hand("A4o"), hand("T9s"), false, spr);
            assertThat(ip + oop).isCloseTo(1, within(1e-12));
        }
    }

    @Test
    void playableHandsAndPositionRealizeMore() {
        assertThat(Realization.playability(hand("T9s"))).isGreaterThan(Realization.playability(hand("T9o")));
        assertThat(Realization.playability(hand("T9o"))).isGreaterThan(Realization.playability(hand("T5o")));
        assertThat(Realization.playability(hand("KQo"))).isGreaterThan(Realization.playability(hand("K7o")));
        Realization v2 = Realization.v2();
        assertThat(v2.share(0.5, hand("JTs"), hand("JTs"), true, 20)).isGreaterThan(0.5);
    }

    @Test
    void threePlayersGetFirstMiddleAndLastFactors() {
        Realization v2 = Realization.v2();
        HandClass hand = hand("A5o");
        double first = v2.flopFactor(hand, 0, 3, 20);
        double middle = v2.flopFactor(hand, 1, 3, 20);
        double last = v2.flopFactor(hand, 2, 3, 20);
        assertThat(first).isLessThan(middle);
        assertThat(middle).isLessThan(last);
        assertThat(middle).isCloseTo((first + last) / 2, within(1e-12));
        assertThat(v2.flopFactor(hand, 1, 3, 0)).isEqualTo(1);
        // Heads-up the second to act is in position.
        assertThat(v2.flopFactor(hand, 1, 2, 20)).isEqualTo(last);
    }

    @Test
    void versionThreeSharpensEquity() {
        Realization v3 = Realization.v3();
        HandClass hand = hand("K7o");
        // Same hand both sides and no position: only the sharpness acts. Weak equity realises less, strong more.
        Realization noPosition = new Realization(3, 1, 1, v3.sharpness());
        assertThat(noPosition.share(0.3, hand, hand, true, 20)).isLessThan(0.3);
        assertThat(noPosition.share(0.7, hand, hand, true, 20)).isGreaterThan(0.7);
        assertThat(noPosition.share(0.5, hand, hand, true, 20)).isCloseTo(0.5, within(1e-12));
        // All-in it is raw equity again, and the two shares always add up to 1.
        assertThat(v3.share(0.3, hand, hand, true, 0)).isCloseTo(0.3, within(1e-12));
        for (double spr : new double[] {0.5, 3, 12}) {
            double one = v3.share(0.35, hand("T9s"), hand("A4o"), true, spr);
            double other = v3.share(0.65, hand("A4o"), hand("T9s"), false, spr);
            assertThat(one + other).isCloseTo(1, within(1e-12));
        }
    }

    @Test
    void versionFourTakesMoreFromHandsBelowTheKnee() {
        Realization v4 = Realization.v4();
        Realization v3Curve = new Realization(4, 1, 1, v4.sharpness());
        double knee = v4.knee();
        // Above the knee the curve is version 3's; below it weak hands keep less, and the curve has no jump.
        assertThat(v4.strength(0.6, 20)).isCloseTo(v3Curve.strength(0.6, 20), within(1e-12));
        assertThat(v4.strength(knee * 0.8, 20)).isLessThan(v3Curve.strength(knee * 0.8, 20));
        assertThat(v4.strength(knee - 1e-9, 20)).isCloseTo(v4.strength(knee, 20), within(1e-6));
        // All-in it is raw equity.
        assertThat(v4.strength(0.2, 0)).isCloseTo(0.2, within(1e-12));
        // A trash hand with 30 % equity out of position keeps less than a fifth of the pot.
        assertThat(v4.share(0.3, hand("72o"), hand("AJs"), false, 15)).isLessThan(0.2);
    }

    @Test
    void versionFiveScalesTheKneeToTheNumberOfPlayers() {
        Realization v4 = Realization.v4();
        Realization v5 = Realization.v5();
        Realization v4Curve =
                new Realization(4, v5.inPosition(), v5.outOfPosition(), v5.sharpness(), v5.knee(), v5.lowSharpness());
        // Heads-up version 5 is version 4's curve; three-way its knee is two thirds of the heads-up one.
        assertThat(v5.strength(0.3, 20)).isCloseTo(v4Curve.strength(0.3, 20), within(1e-12));
        assertThat(v5.kneeFor(2)).isEqualTo(v5.knee());
        assertThat(v5.kneeFor(3)).isCloseTo(v5.knee() * 2 / 3, within(1e-12));
        assertThat(v4.kneeFor(3)).isEqualTo(v4.knee());
        // An even three-way share (33 %) is above version 5's knee: it keeps more than in version 4, where it was
        // below.
        assertThat(v5.strength(0.33, 20, 3)).isCloseTo(Math.pow(0.33, v5.sharpness()), within(1e-12));
        assertThat(v5.strength(0.33, 20, 3)).isGreaterThan(v4Curve.strength(0.33, 20, 3));
        assertThat(v5.toString()).contains("version=5", "inPosition=1.05");
    }

    @Test
    void versionThreeKeepsTheNameItsSavedSolvesCarry() {
        assertThat(Realization.v3().toString())
                .isEqualTo("Realization[version=3, inPosition=1.1, outOfPosition=0.9, sharpness=1.2]");
        assertThat(Realization.v4().toString()).contains("knee=0.45", "lowSharpness=3.0");
    }

    @Test
    void theEffectFadesAsTheStackToPotRatioFalls() {
        Realization v2 = Realization.v2();
        double deep = v2.share(0.5, hand("Q4o"), hand("87s"), false, 20);
        double shallow = v2.share(0.5, hand("Q4o"), hand("87s"), false, 1);
        double allIn = v2.share(0.5, hand("Q4o"), hand("87s"), false, 0);
        assertThat(deep).isLessThan(shallow);
        assertThat(shallow).isLessThan(allIn);
        assertThat(allIn).isCloseTo(0.5, within(1e-12));
    }

    @Test
    void versionSixSharesTheChipsOutExactlyAndLetsStrongHandsWinMoreThanThePot() {
        Realization v6 = Realization.v6();
        for (String[] matchup : new String[][] {{"AA", "KK"}, {"ATo", "AKo"}, {"65s", "AKo"}, {"22", "Q4o"}}) {
            HandClass hero = hand(matchup[0]);
            HandClass villain = hand(matchup[1]);
            for (double spr : new double[] {0, 1.5, 4, 10, 18, 40}) {
                for (double equity : new double[] {0.2, 0.5, 0.82}) {
                    assertThat(v6.share(equity, hero, villain, true, spr)
                                    + v6.share(1 - equity, villain, hero, false, spr))
                            .as("%s against %s, SPR %s", hero, villain, spr)
                            .isCloseTo(1, within(1e-12));
                }
            }
        }
        // Deep, AA (82 % against KK) wins more than the pot after the flop, and a dominated hand keeps less than its
        // equity; all-in, the share is the raw equity.
        assertThat(v6.share(0.82, hand("AA"), hand("KK"), false, 18)).isGreaterThan(1.1);
        assertThat(v6.share(0.27, hand("ATo"), hand("AKo"), false, 18)).isLessThan(0.25);
        assertThat(v6.share(0.82, hand("AA"), hand("KK"), false, 0)).isCloseTo(0.82, within(1e-12));
        // The share rises with equity.
        double previous = Double.NEGATIVE_INFINITY;
        for (int step = 0; step <= 100; step++) {
            double share = v6.share(step / 100.0, hand("KQo"), hand("76s"), false, 10);
            assertThat(share).isGreaterThanOrEqualTo(previous);
            previous = share;
        }
    }

    @Test
    void headsUpFlopsTellDeepStackToPotRatiosApartButThreeWayOnesDoNot() {
        assertThat(Realization.roundedHeadsUpStackToPot(17.8)).isEqualTo(18);
        assertThat(Realization.roundedHeadsUpStackToPot(40)).isEqualTo(18);
        assertThat(Realization.roundedHeadsUpStackToPot(9.2)).isEqualTo(9);
        assertThat(Realization.roundedHeadsUpStackToPot(2)).isEqualTo(Realization.roundedStackToPot(2));
        assertThat(Realization.roundedStackToPot(17.8)).isEqualTo(6);
    }
}
