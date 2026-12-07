package com.gtog.solver.export;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.game.Format;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.PushFoldMenu;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MigrationWriterTest {

    @Test
    void roundsEveryHandToExactlyOneThousand() {
        double[] strategy = new double[169 * 3];
        for (int h = 0; h < 169; h++) {
            strategy[h * 3] = 1 / 3.0;
            strategy[h * 3 + 1] = 1 / 3.0;
            strategy[h * 3 + 2] = 1 / 3.0;
        }
        int[][] tenths = MigrationWriter.tenths(strategy, 3);
        for (int[] hand : tenths) {
            assertThat(hand[0] + hand[1] + hand[2]).isEqualTo(1000);
            assertThat(hand).containsAnyOf(333, 334);
        }
    }

    @Test
    void writesTheSpotsWithTheirChoices(@TempDir Path folder) throws IOException {
        Format format = Format.byCode("mtt-6max-10bb");
        GameTree tree = GameTree.build(format.start(), PushFoldMenu.standard());
        // Untrained: every choice is equally likely, so the reach of each spot is known.
        List<MigrationWriter.Spot> spots = MigrationWriter.spots(tree, 0.001);
        assertThat(spots.getFirst().decision().path()).isEmpty();
        assertThat(spots.getFirst().reach()).isCloseTo(1.0, within(1e-9));
        assertThat(spots).allSatisfy(spot -> assertThat(spot.reach()).isGreaterThanOrEqualTo(0.001));

        Path file = folder.resolve("V3_1__solved_mtt_6max_10bb.sql");
        MigrationWriter.write(file, format, spots, List.of("test run"));
        String sql = Files.readString(file);
        assertThat(sql)
                .contains("UPDATE formats SET source = 'solved' WHERE code = 'mtt-6max-10bb';")
                .contains("SELECT f.id, '', p.id, 2.5, 1, 1.000000, CAST('[[")
                .contains("p.name = 'LJ'")
                .contains("ROW(0, 'fold', NULL), ROW(1, 'allin', 10)")
                .contains("ROW(0, 'fold', NULL), ROW(1, 'call', 1), ROW(2, 'allin', 10)");

        // An applied migration must never change: writing the same file again is refused and leaves it as it was.
        assertThatThrownBy(() -> MigrationWriter.write(file, format, spots, List.of("another run")))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("exists");
        assertThat(Files.readString(file)).isEqualTo(sql);
    }
}
