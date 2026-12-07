package com.gtog.solver.card;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The 169 preflop hand classes with the IDs of the frontend grid ({@code Poker/HandGrid.ts}) and the database: 1–13
 * pairs from AA to 22, 14–91 suited hands row by row (AKs, AQs, … 32s), 92–169 offsuit hands (AKo, AQo, KQo, … 32o).
 * Index {@code id - 1} is used for arrays.
 */
public record HandClass(int id, int highRank, int lowRank, boolean suited) {

    public static final int COUNT = 169;
    public static final int TOTAL_COMBOS = 1326;

    private static final List<HandClass> ALL = build();
    /** The class index of every two-card combo, by the two card numbers. */
    private static final int[][] INDEX_OF_CARDS = buildIndex();

    public static List<HandClass> all() {
        return ALL;
    }

    public static HandClass byId(int id) {
        if (id < 1 || id > COUNT) {
            throw new IllegalArgumentException("Hand " + id + " does not exist");
        }
        return ALL.get(id - 1);
    }

    /** The class index (0–168) of two hole cards. */
    public static int indexOf(int first, int second) {
        return INDEX_OF_CARDS[first][second];
    }

    public static HandClass parse(String name) {
        for (HandClass hand : ALL) {
            if (hand.name().equals(name)) {
                return hand;
            }
        }
        throw new IllegalArgumentException("Unknown hand: " + name);
    }

    public int index() {
        return id - 1;
    }

    public boolean pair() {
        return highRank == lowRank;
    }

    /** 6 for a pair, 4 suited, 12 offsuit. */
    public int comboCount() {
        return pair() ? 6 : suited ? 4 : 12;
    }

    public String name() {
        String ranks = "" + Cards.rankChar(highRank) + Cards.rankChar(lowRank);
        return pair() ? ranks : ranks + (suited ? "s" : "o");
    }

    /** Every two-card combo of the class, each as {@code {high card, low card}}. */
    public List<int[]> combos() {
        List<int[]> combos = new ArrayList<>(comboCount());
        for (int first = 0; first < Cards.SUITS; first++) {
            for (int second = 0; second < Cards.SUITS; second++) {
                boolean sameSuit = first == second;
                if (pair() ? first < second : sameSuit == suited) {
                    combos.add(new int[] {Cards.card(highRank, first), Cards.card(lowRank, second)});
                }
            }
        }
        return combos;
    }

    @Override
    public String toString() {
        return name();
    }

    private static List<HandClass> build() {
        // Grid row/column 0 is the ace; rank 12 is the ace.
        List<HandClass> hands = new ArrayList<>(COUNT);
        int id = 1;
        for (int cell = 0; cell < Cards.RANKS; cell++) {
            hands.add(new HandClass(id++, 12 - cell, 12 - cell, false));
        }
        for (int row = 0; row < Cards.RANKS; row++) {
            for (int col = row + 1; col < Cards.RANKS; col++) {
                hands.add(new HandClass(id++, 12 - row, 12 - col, true));
            }
        }
        for (int row = 1; row < Cards.RANKS; row++) {
            for (int col = 0; col < row; col++) {
                hands.add(new HandClass(id++, 12 - col, 12 - row, false));
            }
        }
        return List.copyOf(hands);
    }

    private static int[][] buildIndex() {
        int[][] index = new int[Cards.COUNT][Cards.COUNT];
        for (int[] row : index) {
            Arrays.fill(row, -1);
        }
        for (HandClass hand : ALL) {
            for (int[] combo : hand.combos()) {
                index[combo[0]][combo[1]] = hand.index();
                index[combo[1]][combo[0]] = hand.index();
            }
        }
        return index;
    }
}
