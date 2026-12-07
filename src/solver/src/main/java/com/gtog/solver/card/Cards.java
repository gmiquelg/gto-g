package com.gtog.solver.card;

/**
 * Cards as integers 0–51: {@code rank * 4 + suit}, with ranks 0 (deuce) to 12 (ace) and suits 0–3. A set of cards is a
 * {@code long} mask with one 16-bit lane per suit, so the 13 rank bits of each suit can be read directly by the
 * evaluator.
 */
public final class Cards {

    public static final int COUNT = 52;
    public static final int RANKS = 13;
    public static final int SUITS = 4;

    private static final String RANK_CHARS = "23456789TJQKA";
    private static final String SUIT_CHARS = "cdhs";

    private Cards() {}

    public static int card(int rank, int suit) {
        return rank * SUITS + suit;
    }

    public static int rank(int card) {
        return card / SUITS;
    }

    public static int suit(int card) {
        return card % SUITS;
    }

    /** The mask bit of one card: rank bit {@code rank} in the lane of its suit. */
    public static long bit(int card) {
        return 1L << (suit(card) * 16 + rank(card));
    }

    public static long mask(int... cards) {
        long mask = 0;
        for (int card : cards) {
            mask |= bit(card);
        }
        return mask;
    }

    /** Parses a card such as {@code As} or {@code Td}. */
    public static int parse(String text) {
        if (text.length() != 2) {
            throw new IllegalArgumentException("A card is a rank and a suit, such as As: " + text);
        }
        int rank = RANK_CHARS.indexOf(Character.toUpperCase(text.charAt(0)));
        int suit = SUIT_CHARS.indexOf(Character.toLowerCase(text.charAt(1)));
        if (rank < 0 || suit < 0) {
            throw new IllegalArgumentException("Unknown card: " + text);
        }
        return card(rank, suit);
    }

    public static String name(int card) {
        return "" + RANK_CHARS.charAt(rank(card)) + SUIT_CHARS.charAt(suit(card));
    }

    public static char rankChar(int rank) {
        return RANK_CHARS.charAt(rank);
    }
}
