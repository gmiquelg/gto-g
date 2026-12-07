package com.gtog.solver.equity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gtog.solver.card.HandClass;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks the committed table in {@code data/hu-equity.csv}, and that saving and loading keep the values. */
class EquityTableTest {

    private static EquityTable committed() throws IOException {
        Path file = Path.of(System.getProperty("gtog.solver.data", "data"), "hu-equity.csv");
        assertThat(file)
                .as("generate it with: java -jar target/gtog-solver.jar equity")
                .exists();
        return EquityTable.load(file);
    }

    @Test
    void committedTableIsConsistent() throws IOException {
        EquityTable table = committed();
        for (int a = 0; a < HandClass.COUNT; a++) {
            assertThat(table.equity(a, a)).isCloseTo(0.5, within(1e-6));
            for (int b = 0; b < HandClass.COUNT; b++) {
                assertThat(table.equity(a, b) + table.equity(b, a)).isCloseTo(1.0, within(2e-6));
            }
        }
    }

    @Test
    void committedTableMatchesDirectEnumeration() throws IOException {
        EquityTable table = committed();
        for (String[] pair :
                new String[][] {{"AA", "KK"}, {"AKs", "QQ"}, {"T9s", "A5o"}, {"22", "AKo"}, {"72o", "32s"}}) {
            HandClass a = HandClass.parse(pair[0]);
            HandClass b = HandClass.parse(pair[1]);
            assertThat(table.equity(a.index(), b.index()))
                    .as(pair[0] + " vs " + pair[1])
                    .isCloseTo(HeadsUpEquity.classEquity(a, b), within(1e-6));
        }
    }

    @Test
    void countsComboPairsWithCardRemoval() throws IOException {
        EquityTable table = committed();
        int aces = HandClass.parse("AA").index();
        assertThat(table.comboPairs(aces, HandClass.parse("KK").index())).isEqualTo(36);
        assertThat(table.comboPairs(aces, aces)).isEqualTo(6);
        assertThat(table.comboPairs(aces, HandClass.parse("AKo").index())).isEqualTo(6 * 12 - 6 * 6);
    }

    @Test
    void savesAndLoadsTheSameValues(@TempDir Path folder) throws IOException {
        EquityTable table = committed();
        Path copy = folder.resolve("copy.csv");
        table.save(copy);
        assertThat(Files.readString(copy)).startsWith("# GTO-G");
        EquityTable loaded = EquityTable.load(copy);
        assertThat(loaded.equity(5, 120)).isEqualTo(table.equity(5, 120));
    }
}
