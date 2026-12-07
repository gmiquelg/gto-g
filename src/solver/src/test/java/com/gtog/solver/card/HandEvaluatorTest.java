package com.gtog.solver.card;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.BitSet;
import org.junit.jupiter.api.Test;

class HandEvaluatorTest {

    private static int eval(String cards) {
        String[] names = cards.split(" ");
        int[] parsed = new int[names.length];
        for (int index = 0; index < names.length; index++) {
            parsed[index] = Cards.parse(names[index]);
        }
        return HandEvaluator.evaluate(parsed);
    }

    private static int category(String cards) {
        return HandEvaluator.category(eval(cards));
    }

    @Test
    void recognisesEveryCategory() {
        assertThat(category("As Ks Qs Js Ts 2d 3c")).isEqualTo(HandEvaluator.STRAIGHT_FLUSH);
        assertThat(category("9h 9d 9s 9c Ad 2c 3s")).isEqualTo(HandEvaluator.QUADS);
        assertThat(category("9h 9d 9s Kc Kd 2c 3s")).isEqualTo(HandEvaluator.FULL_HOUSE);
        assertThat(category("2h 7h 9h Jh Ah Kd Qc")).isEqualTo(HandEvaluator.FLUSH);
        assertThat(category("5c 6d 7h 8s 9c Kd 2c")).isEqualTo(HandEvaluator.STRAIGHT);
        assertThat(category("7c 7d 7h Ks 9c 4d 2c")).isEqualTo(HandEvaluator.TRIPS);
        assertThat(category("7c 7d Kh Ks 9c 4d 2c")).isEqualTo(HandEvaluator.TWO_PAIR);
        assertThat(category("7c 7d Kh As 9c 4d 2c")).isEqualTo(HandEvaluator.PAIR);
        assertThat(category("7c 8d Kh As 9c 4d 2c")).isEqualTo(HandEvaluator.HIGH_CARD);
    }

    @Test
    void handlesTheWheelAndItsStraightFlush() {
        assertThat(category("Ac 2d 3h 4s 5c Kd Kh")).isEqualTo(HandEvaluator.STRAIGHT);
        assertThat(eval("Ac 2d 3h 4s 5c Kd Qh")).isLessThan(eval("2c 3d 4h 5s 6c Kd Qh"));
        assertThat(category("Ah 2h 3h 4h 5h Kd Qc")).isEqualTo(HandEvaluator.STRAIGHT_FLUSH);
        assertThat(eval("Ah 2h 3h 4h 5h Kd Qc")).isLessThan(eval("6h 2h 3h 4h 5h Kd Qc"));
    }

    @Test
    void comparesKickersAndPicksTheBestFive() {
        assertThat(eval("Ac Ad Kh 9s 7c 4d 2c")).isGreaterThan(eval("Ac Ad Qh Js 9c 4d 2c"));
        // Three pairs: the best two plus the best other card.
        assertThat(eval("Kc Kd 9h 9s 4c 4d Ac")).isEqualTo(eval("Kh Ks 9c 9d 2c 2d As"));
        // Two trips make a full house with the lower trips as the pair.
        assertThat(eval("Kc Kd Kh 9s 9c 9d 2c")).isEqualTo(eval("Kc Kd Kh 9s 9c 3d 2c"));
        // Six cards of a suit: the best five count.
        assertThat(eval("Ah Kh 9h 7h 4h 2h Qc")).isGreaterThan(eval("Ah Kh 9h 7h 3h 2h Qc"));
        // Equal hands from different cards tie.
        assertThat(eval("As Kd Qh Js 9c 4d 2c")).isEqualTo(eval("Ac Kh Qd Jc 9s 4h 2h"));
    }

    @Test
    void countsEveryFiveCardHandByCategory() {
        long[] counts = new long[9];
        BitSet distinct = new BitSet(9 << 20);
        for (int a = 0; a < 52; a++)
            for (int b = a + 1; b < 52; b++)
                for (int c = b + 1; c < 52; c++)
                    for (int d = c + 1; d < 52; d++)
                        for (int e = d + 1; e < 52; e++) {
                            int value = HandEvaluator.evaluate(Cards.mask(a, b, c, d, e));
                            counts[HandEvaluator.category(value)]++;
                            distinct.set(value);
                        }
        assertThat(counts).containsExactly(1_302_540, 1_098_240, 123_552, 54_912, 10_200, 5_108, 3_744, 624, 40);
        assertThat(distinct.cardinality()).isEqualTo(7_462);
    }

    /** All 133,784,560 seven-card hands, against the known count of each category. */
    @Test
    void countsEverySevenCardHandByCategory() {
        long[] bits = new long[52];
        for (int card = 0; card < 52; card++) {
            bits[card] = Cards.bit(card);
        }
        long[] counts = new long[9];
        BitSet distinct = new BitSet(9 << 20);
        for (int a = 0; a < 52; a++) {
            long ma = bits[a];
            for (int b = a + 1; b < 52; b++) {
                long mb = ma | bits[b];
                for (int c = b + 1; c < 52; c++) {
                    long mc = mb | bits[c];
                    for (int d = c + 1; d < 52; d++) {
                        long md = mc | bits[d];
                        for (int e = d + 1; e < 52; e++) {
                            long me = md | bits[e];
                            for (int f = e + 1; f < 52; f++) {
                                long mf = me | bits[f];
                                for (int g = f + 1; g < 52; g++) {
                                    int value = HandEvaluator.evaluate(mf | bits[g]);
                                    counts[value >>> 20]++;
                                    distinct.set(value);
                                }
                            }
                        }
                    }
                }
            }
        }
        assertThat(counts)
                .containsExactly(
                        23_294_460,
                        58_627_800,
                        31_433_400,
                        6_461_620,
                        6_180_020,
                        4_047_644,
                        3_473_184,
                        224_848,
                        41_584);
        assertThat(distinct.cardinality()).isEqualTo(4_824);
    }
}
