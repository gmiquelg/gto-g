package com.gtog.solver;

import static org.assertj.core.api.Assertions.assertThat;

import com.gtog.solver.cfr.Realization;
import com.gtog.solver.game.Format;
import org.junit.jupiter.api.Test;

class MainTest {

    @Test
    void cashKeepsVersionThreeAndTournamentsUseVersionFive() {
        assertThat(Main.realizationOf(Format.byCode("cash-6max-100bb"))).isEqualTo(Realization.v7());
        assertThat(Main.realizationOf(Format.byCode("mtt-6max-100bb"))).isEqualTo(Realization.v5());
        assertThat(Main.realizationOf(Format.byCode("mtt-9max-15bb"))).isEqualTo(Realization.v5());
    }
}
