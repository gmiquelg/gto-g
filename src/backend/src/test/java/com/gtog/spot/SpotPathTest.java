package com.gtog.spot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gtog.spot.SpotPath.Step;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class SpotPathTest {

    @Test
    void readsAndWritesEveryAction() {
        String path = "UTG+1:F LJ:R2.5 HJ:C CO:R22 BTN:A SB:X";

        assertThat(SpotPath.parse(path))
                .containsExactly(
                        new Step("UTG+1", ActionKind.FOLD, null),
                        new Step("LJ", ActionKind.RAISE, new BigDecimal("2.5")),
                        new Step("HJ", ActionKind.CALL, null),
                        new Step("CO", ActionKind.RAISE, new BigDecimal("22")),
                        new Step("BTN", ActionKind.ALLIN, null),
                        new Step("SB", ActionKind.CHECK, null));
        assertThat(SpotPath.print(SpotPath.parse(path))).isEqualTo(path);
    }

    @Test
    void theFirstSpotHasTheEmptyPath() {
        assertThat(SpotPath.parse("")).isEmpty();
        assertThat(SpotPath.append("", new Step("LJ", ActionKind.FOLD, null))).isEqualTo("LJ:F");
        assertThat(SpotPath.append("LJ:F", new Step("HJ", ActionKind.RAISE, new BigDecimal("2.50"))))
                .isEqualTo("LJ:F HJ:R2.5");
    }

    @Test
    void rejectsMalformedSteps() {
        for (String path : List.of("LJ", "LJ:", ":F", "LJ:Z", "LJ:F2", "LJ:R", "LJ:R-1", "LJ:R2.50", "LJ:F  HJ:F")) {
            assertThatThrownBy(() -> SpotPath.parse(path)).as(path).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
