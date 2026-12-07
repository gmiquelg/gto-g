package com.gtog.solver.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AmountsTest {

    @Test
    void writesAmountsWithoutTrailingZeros() {
        assertThat(Amounts.format(2.5)).isEqualTo("2.5");
        assertThat(Amounts.format(22)).isEqualTo("22");
        assertThat(Amounts.format(0.25)).isEqualTo("0.25");
    }

    @Test
    void dropsFloatingPointNoiseBeyondTwoDecimals() {
        assertThat(Amounts.format(1.2000000000000002)).isEqualTo("1.2");
        assertThat(Amounts.format(8.600000000000001)).isEqualTo("8.6");
        assertThat(Amounts.format(0.1 + 0.2)).isEqualTo("0.3");
    }
}
