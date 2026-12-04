package com.gtog.study;

/**
 * Hand IDs of the 13x13 preflop grid. The mapping is defined by the frontend: 1-13 pairs (AA..22), 14-91 suited
 * hands, 92-169 offsuit hands.
 */
final class HandIds {

    static final int MIN = 1;
    static final int MAX = 169;

    private HandIds() {}
}
