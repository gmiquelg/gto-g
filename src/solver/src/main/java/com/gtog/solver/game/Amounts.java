package com.gtog.solver.game;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Amounts in BB written as the backend writes them: at most 2 decimals, as in the database columns ({@code DECIMAL(7,
 * 2)}), and no trailing zeros (2.5, 7.5, 22). Sums of sizes carry floating-point noise (0.5 + 0.7 =
 * 1.2000000000000002), which the rounding removes.
 */
public final class Amounts {

    private Amounts() {}

    public static String format(double amount) {
        return BigDecimal.valueOf(amount)
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }
}
