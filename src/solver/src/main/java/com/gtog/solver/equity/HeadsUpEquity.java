package com.gtog.solver.equity;

import com.gtog.solver.card.Cards;
import com.gtog.solver.card.HandClass;
import com.gtog.solver.card.HandEvaluator;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

/**
 * Exact heads-up all-in equity: every one of the 1,712,304 five-card boards is dealt for each matchup. Ties count as
 * half a win.
 *
 * <p>The full class-vs-class table needs 1.6 million combo-vs-combo matchups. Matchups that differ only by a renaming
 * of the suits have the same equity, and a matchup seen from the other side has one minus it, so only the distinct
 * matchups (about 47,000) are computed.
 */
public final class HeadsUpEquity {

    private static final int[][] SUIT_PERMUTATIONS = permutations();

    private HeadsUpEquity() {}

    /** The equity of hand {@code a} (two cards) against hand {@code b}, over every board. */
    public static double comboEquity(int a1, int a2, int b1, int b2) {
        long handA = Cards.mask(a1, a2);
        long handB = Cards.mask(b1, b2);
        if (Long.bitCount(handA | handB) != 4) {
            throw new IllegalArgumentException("The two hands share a card");
        }
        long[] deck = deckWithout(handA | handB);
        int size = deck.length;
        long wins = 0;
        long ties = 0;
        long boards = 0;
        for (int c1 = 0; c1 < size - 4; c1++) {
            long b1Mask = deck[c1];
            for (int c2 = c1 + 1; c2 < size - 3; c2++) {
                long b2Mask = b1Mask | deck[c2];
                for (int c3 = c2 + 1; c3 < size - 2; c3++) {
                    long b3Mask = b2Mask | deck[c3];
                    for (int c4 = c3 + 1; c4 < size - 1; c4++) {
                        long b4Mask = b3Mask | deck[c4];
                        for (int c5 = c4 + 1; c5 < size; c5++) {
                            long board = b4Mask | deck[c5];
                            int valueA = HandEvaluator.evaluate(board | handA);
                            int valueB = HandEvaluator.evaluate(board | handB);
                            if (valueA > valueB) {
                                wins++;
                            } else if (valueA == valueB) {
                                ties++;
                            }
                            boards++;
                        }
                    }
                }
            }
        }
        return (wins + ties / 2.0) / boards;
    }

    /** The equity of class {@code a} against class {@code b}: the average over their combos that share no card. */
    public static double classEquity(HandClass a, HandClass b) {
        double sum = 0;
        int count = 0;
        for (int[] comboA : a.combos()) {
            for (int[] comboB : b.combos()) {
                if (!overlaps(comboA, comboB)) {
                    sum += comboEquity(comboA[0], comboA[1], comboB[0], comboB[1]);
                    count++;
                }
            }
        }
        return sum / count;
    }

    /**
     * Computes the full 169 × 169 table on every core. {@code progress} receives the number of distinct matchups done
     * so far, after each one.
     */
    public static EquityTable computeTable(IntConsumer progress) {
        List<HandClass> hands = HandClass.all();
        int[] keys = distinctMatchups(hands);
        double[] equities = new double[keys.length];
        AtomicInteger done = new AtomicInteger();
        IntStream.range(0, keys.length).parallel().forEach(index -> {
            int key = keys[index];
            equities[index] = comboEquity(key >>> 18 & 63, key >>> 12 & 63, key >>> 6 & 63, key & 63);
            progress.accept(done.incrementAndGet());
        });

        double[][] table = new double[HandClass.COUNT][HandClass.COUNT];
        for (HandClass a : hands) {
            for (HandClass b : hands) {
                double sum = 0;
                int count = 0;
                for (int[] comboA : a.combos()) {
                    for (int[] comboB : b.combos()) {
                        if (overlaps(comboA, comboB)) {
                            continue;
                        }
                        int forward = canonical(comboA[0], comboA[1], comboB[0], comboB[1]);
                        int backward = canonical(comboB[0], comboB[1], comboA[0], comboA[1]);
                        double stored = equities[Arrays.binarySearch(keys, Math.min(forward, backward))];
                        sum += forward <= backward ? stored : 1 - stored;
                        count++;
                    }
                }
                table[a.index()][b.index()] = sum / count;
            }
        }
        return new EquityTable(table);
    }

    /** How many distinct matchups {@link #computeTable} computes. */
    public static int distinctMatchupCount() {
        return distinctMatchups(HandClass.all()).length;
    }

    /** The sorted canonical keys of every matchup, each stored once for both sides. */
    private static int[] distinctMatchups(List<HandClass> hands) {
        BitSet seen = new BitSet(1 << 24);
        for (HandClass a : hands) {
            for (HandClass b : hands) {
                for (int[] comboA : a.combos()) {
                    for (int[] comboB : b.combos()) {
                        if (!overlaps(comboA, comboB)) {
                            int forward = canonical(comboA[0], comboA[1], comboB[0], comboB[1]);
                            int backward = canonical(comboB[0], comboB[1], comboA[0], comboA[1]);
                            seen.set(Math.min(forward, backward));
                        }
                    }
                }
            }
        }
        return seen.stream().toArray();
    }

    /**
     * The smallest key of the matchup over all 24 suit renamings. A key packs the four cards in 6 bits each: hand A's
     * higher card, its lower card, then hand B's.
     */
    static int canonical(int a1, int a2, int b1, int b2) {
        int best = Integer.MAX_VALUE;
        for (int[] permutation : SUIT_PERMUTATIONS) {
            int x1 = rename(a1, permutation);
            int x2 = rename(a2, permutation);
            int y1 = rename(b1, permutation);
            int y2 = rename(b2, permutation);
            int key = Math.max(x1, x2) << 18 | Math.min(x1, x2) << 12 | Math.max(y1, y2) << 6 | Math.min(y1, y2);
            best = Math.min(best, key);
        }
        return best;
    }

    private static int rename(int card, int[] permutation) {
        return Cards.card(Cards.rank(card), permutation[Cards.suit(card)]);
    }

    static boolean overlaps(int[] a, int[] b) {
        return a[0] == b[0] || a[0] == b[1] || a[1] == b[0] || a[1] == b[1];
    }

    private static long[] deckWithout(long dead) {
        long[] deck = new long[Cards.COUNT - Long.bitCount(dead)];
        int size = 0;
        for (int card = 0; card < Cards.COUNT; card++) {
            long bit = Cards.bit(card);
            if ((dead & bit) == 0) {
                deck[size++] = bit;
            }
        }
        return deck;
    }

    private static int[][] permutations() {
        int[][] result = new int[24][];
        int count = 0;
        for (int a = 0; a < 4; a++) {
            for (int b = 0; b < 4; b++) {
                for (int c = 0; c < 4; c++) {
                    int d = 6 - a - b - c;
                    if (a != b && a != c && b != c && d >= 0 && d < 4 && d != a && d != b && d != c) {
                        result[count++] = new int[] {a, b, c, d};
                    }
                }
            }
        }
        return result;
    }
}
