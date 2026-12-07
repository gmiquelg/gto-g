package com.gtog.solver.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HandClassTest {

    @Test
    void usesTheFrontendHandIds() {
        assertThat(HandClass.byId(1).name()).isEqualTo("AA");
        assertThat(HandClass.byId(13).name()).isEqualTo("22");
        assertThat(HandClass.byId(14).name()).isEqualTo("AKs");
        assertThat(HandClass.byId(25).name()).isEqualTo("A2s");
        assertThat(HandClass.byId(26).name()).isEqualTo("KQs");
        assertThat(HandClass.byId(91).name()).isEqualTo("32s");
        assertThat(HandClass.byId(92).name()).isEqualTo("AKo");
        assertThat(HandClass.byId(93).name()).isEqualTo("AQo");
        assertThat(HandClass.byId(94).name()).isEqualTo("KQo");
        assertThat(HandClass.byId(169).name()).isEqualTo("32o");
    }

    @Test
    void coversEveryComboExactlyOnce() {
        Set<Integer> seen = new HashSet<>();
        int total = 0;
        for (HandClass hand : HandClass.all()) {
            assertThat(hand.combos()).hasSize(hand.comboCount());
            for (int[] combo : hand.combos()) {
                assertThat(seen.add(Math.min(combo[0], combo[1]) * 52 + Math.max(combo[0], combo[1])))
                        .isTrue();
                assertThat(HandClass.indexOf(combo[0], combo[1])).isEqualTo(hand.index());
                assertThat(HandClass.indexOf(combo[1], combo[0])).isEqualTo(hand.index());
                total++;
            }
        }
        assertThat(total).isEqualTo(HandClass.TOTAL_COMBOS);
        assertThat(HandClass.all()).hasSize(HandClass.COUNT);
    }

    @Test
    void parsesNames() {
        assertThat(HandClass.parse("T9s").name()).isEqualTo("T9s");
        assertThat(HandClass.parse("72o").comboCount()).isEqualTo(12);
        assertThatThrownBy(() -> HandClass.parse("XX")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> HandClass.byId(170)).isInstanceOf(IllegalArgumentException.class);
    }
}
