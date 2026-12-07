package com.gtog.solver.card;

/**
 * Evaluates the best five-card hand among five to seven cards. The result is an {@code int} where a higher value is a
 * better hand and equal values tie: the category in bits 20–23, then up to five ranks of four bits each, most
 * significant first.
 *
 * <p>It works on the suit lanes of a {@link Cards} mask, with bit operations only (no large lookup table): flushes and
 * straights from 13-bit rank masks, pairs, trips and quads from how the four suit masks overlap.
 */
public final class HandEvaluator {

    public static final int HIGH_CARD = 0;
    public static final int PAIR = 1;
    public static final int TWO_PAIR = 2;
    public static final int TRIPS = 3;
    public static final int STRAIGHT = 4;
    public static final int FLUSH = 5;
    public static final int FULL_HOUSE = 6;
    public static final int QUADS = 7;
    public static final int STRAIGHT_FLUSH = 8;

    private static final int RANK_MASK = 0x1FFF;
    private static final int ACE = 12;

    /** The top rank of the best straight in a 13-bit rank mask, or -1. The wheel (A-2-3-4-5) has top rank 3 (five). */
    private static final byte[] STRAIGHT_TOP = new byte[1 << 13];

    static {
        for (int mask = 0; mask < STRAIGHT_TOP.length; mask++) {
            STRAIGHT_TOP[mask] = (byte) findStraightTop(mask);
        }
    }

    private HandEvaluator() {}

    public static int evaluate(int... cards) {
        return evaluate(Cards.mask(cards));
    }

    /** Evaluates the cards of a {@link Cards} mask (five to seven cards). */
    public static int evaluate(long cards) {
        int clubs = (int) cards & RANK_MASK;
        int diamonds = (int) (cards >>> 16) & RANK_MASK;
        int hearts = (int) (cards >>> 32) & RANK_MASK;
        int spades = (int) (cards >>> 48) & RANK_MASK;

        // With seven cards a flush excludes quads and full houses, so it is checked first.
        int flush = flushSuit(clubs, diamonds, hearts, spades);
        if (flush != 0) {
            int straightFlush = STRAIGHT_TOP[flush];
            if (straightFlush >= 0) {
                return value(STRAIGHT_FLUSH, straightFlush);
            }
            return value(FLUSH, top(flush, 5));
        }

        int ranks = clubs | diamonds | hearts | spades;
        int quads = clubs & diamonds & hearts & spades;
        if (quads != 0) {
            int quad = highest(quads);
            return value(QUADS, (quad << 4) | highest(ranks & ~(1 << quad)));
        }
        // Ranks held three or more times, and ranks held exactly twice (an even count, quads already excluded).
        int threes = ((clubs & diamonds) | (hearts & spades)) & ((clubs & hearts) | (diamonds & spades));
        int pairs = ranks ^ (clubs ^ diamonds ^ hearts ^ spades);
        if (threes != 0) {
            int trip = highest(threes);
            int fill = pairs | (threes & ~(1 << trip));
            if (fill != 0) {
                return value(FULL_HOUSE, (trip << 4) | highest(fill));
            }
        }
        int straight = STRAIGHT_TOP[ranks];
        if (straight >= 0) {
            return value(STRAIGHT, straight);
        }
        if (threes != 0) {
            int trip = highest(threes);
            return value(TRIPS, (trip << 8) | top(ranks & ~(1 << trip), 2));
        }
        if (pairs != 0) {
            int high = highest(pairs);
            int rest = pairs & ~(1 << high);
            if (rest != 0) {
                int low = highest(rest);
                int kicker = highest(ranks & ~(1 << high) & ~(1 << low));
                return value(TWO_PAIR, (high << 8) | (low << 4) | kicker);
            }
            return value(PAIR, (high << 12) | top(ranks & ~(1 << high), 3));
        }
        return value(HIGH_CARD, top(ranks, 5));
    }

    public static int category(int value) {
        return value >>> 20;
    }

    private static int value(int category, int ranks) {
        return (category << 20) | ranks;
    }

    /** The rank mask of the suit with five or more cards, or 0. */
    private static int flushSuit(int clubs, int diamonds, int hearts, int spades) {
        if (Integer.bitCount(clubs) >= 5) return clubs;
        if (Integer.bitCount(diamonds) >= 5) return diamonds;
        if (Integer.bitCount(hearts) >= 5) return hearts;
        if (Integer.bitCount(spades) >= 5) return spades;
        return 0;
    }

    private static int highest(int mask) {
        return 31 - Integer.numberOfLeadingZeros(mask);
    }

    /** The {@code count} highest ranks of a mask, packed four bits each, highest first. */
    private static int top(int mask, int count) {
        int packed = 0;
        for (int index = 0; index < count; index++) {
            int rank = highest(mask);
            packed = (packed << 4) | rank;
            mask &= ~(1 << rank);
        }
        return packed;
    }

    private static int findStraightTop(int mask) {
        for (int top = ACE; top >= 4; top--) {
            int run = 0x1F << (top - 4);
            if ((mask & run) == run) {
                return top;
            }
        }
        int wheel = (1 << ACE) | 0xF;
        return (mask & wheel) == wheel ? 3 : -1;
    }
}
