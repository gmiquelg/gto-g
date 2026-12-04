package com.gtog;

import static org.assertj.core.api.Assertions.assertThat;

import com.gtog.common.TestDatabaseConfiguration;
import com.gtog.spot.ActionKind;
import com.gtog.spot.SpotChecker;
import com.gtog.spot.SpotRepository;
import com.gtog.spot.SpotRepository.Format;
import com.gtog.spot.SpotRepository.StoredAction;
import com.gtog.spot.SpotRepository.StoredSpot;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Applies the schema plus the seed data (db/seed, loaded only by the application) to the test database and checks
 * the result, then restores the schema-only database the other tests expect.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SeedDataTest {

    private static final int HAND_COUNT = 169;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void applySeed() {
        rebuild("classpath:db/migration", "classpath:db/seed");
    }

    @AfterEach
    void restoreSchemaOnly() {
        rebuild("classpath:db/migration");
    }

    @Test
    void createsTheMainMenuWithTranslationKeys() {
        List<Map<String, Object>> items = jdbc.queryForList("""
                SELECT i.name, i.route, i.icon FROM menu_item i JOIN menu m ON m.id = i.menu_id
                WHERE m.code = 'MMAIN' ORDER BY i.sort_order""");

        assertThat(items)
                .extracting(item -> item.get("name") + " " + item.get("route") + " " + item.get("icon"))
                .containsExactly("menu.home / home", "menu.trainer /trainer trainer", "menu.study /study study");
    }

    @Test
    void createsThePositionsOfEachTableSizeInActionOrder() {
        assertThat(positionNames(6)).containsExactly("LJ", "HJ", "CO", "BTN", "SB", "BB");
        assertThat(positionNames(9)).containsExactly("UTG", "UTG+1", "UTG+2", "LJ", "HJ", "CO", "BTN", "SB", "BB");
    }

    @Test
    void createsOneCompleteOpenRangePerPositionExceptTheBigBlind() {
        assertThat(jdbc.queryForList("""
                        SELECT p.name FROM ranges r JOIN positions p ON p.id = r.hero_position_id
                        WHERE r.situation_type = 'RFI' AND r.villain_position_id IS NULL ORDER BY p.sort_order""", String.class)).containsExactly("LJ", "HJ", "CO", "BTN", "SB");

        // Every hand of every range has exactly one action at 100 %.
        List<Map<String, Object>> perRange = jdbc.queryForList("""
                SELECT range_id, COUNT(*) AS actions, COUNT(DISTINCT hand_id) AS hands, MIN(frequency) AS low,
                       MAX(frequency) AS high
                FROM range_actions GROUP BY range_id""");
        assertThat(perRange).hasSize(5).allSatisfy(range -> {
            assertThat(((Number) range.get("actions")).intValue()).isEqualTo(HAND_COUNT);
            assertThat(((Number) range.get("hands")).intValue()).isEqualTo(HAND_COUNT);
            assertThat(((Number) range.get("low")).doubleValue()).isEqualTo(100);
            assertThat(((Number) range.get("high")).doubleValue()).isEqualTo(100);
        });
    }

    @Test
    void openRangesWidenFromEarlyToLatePosition() {
        // Hand IDs: 1 = AA, 13 = 22, 169 = 32o.
        assertThat(actionOf("LJ", 1)).isEqualTo("raise");
        assertThat(actionOf("LJ", 13)).isEqualTo("fold");
        assertThat(actionOf("BTN", 13)).isEqualTo("raise");
        assertThat(actionOf("BTN", 169)).isEqualTo("fold");
        assertThat(raiseCount("LJ"))
                .isLessThan(raiseCount("HJ"))
                .isLessThan(raiseCount("CO"))
                .isLessThan(raiseCount("BTN"));
    }

    @Test
    void movesTheOpenRangesToTheFirstInSpotsWithTheSameFrequencies() {
        SpotRepository spots = spotRepository();
        Format cash = spots.findFormat("cash-6max-100bb").orElseThrow();
        List<StoredSpot> stored = spots.findSpots(cash.id());

        assertThat(stored)
                .extracting(spot -> spot.actor() + " '" + spot.path() + "'")
                .containsExactly(
                        "LJ ''", "HJ 'LJ:F'", "CO 'LJ:F HJ:F'", "BTN 'LJ:F HJ:F CO:F'", "SB 'LJ:F HJ:F CO:F BTN:F'");
        assertThat(stored).allSatisfy(spot -> {
            assertThat(spot.actions())
                    .extracting(StoredAction::kind)
                    .containsExactly(ActionKind.FOLD, ActionKind.RAISE);
            for (int handId = 1; handId <= HAND_COUNT; handId++) {
                int raise = actionOf(spot.actor(), handId).equals("raise") ? 1000 : 0;
                assertThat(spot.strategy()[handId - 1])
                        .as(spot.actor() + " hand " + handId)
                        .containsExactly(1000 - raise, raise);
            }
        });
        assertThat(stored.getLast().actions().getLast().sizeBb()).isEqualByComparingTo("3");
    }

    @Test
    void everyFormatsSpotsPassTheChecks() {
        SpotRepository spots = spotRepository();
        List<Format> formats = spots.findFormats();

        assertThat(formats).hasSize(17);
        assertThat(formats)
                .filteredOn(Format::available)
                .extracting(Format::code)
                .containsExactly("cash-6max-100bb");
        for (Format format : formats) {
            assertThat(SpotChecker.check(format, positionNames(format.tableSize()), spots.findSpots(format.id())))
                    .as(format.code())
                    .isEmpty();
        }
    }

    private List<String> positionNames(int tableSize) {
        return jdbc.queryForList(
                "SELECT name FROM positions WHERE table_size = ? ORDER BY sort_order", String.class, tableSize);
    }

    private SpotRepository spotRepository() {
        return new SpotRepository(jdbc, JsonMapper.builder().build());
    }

    private String actionOf(String position, int handId) {
        return jdbc.queryForObject("""
                SELECT a.action FROM range_actions a JOIN ranges r ON r.id = a.range_id
                JOIN positions p ON p.id = r.hero_position_id WHERE p.table_size = 6 AND p.name = ? AND a.hand_id = ?""", String.class, position, handId);
    }

    private int raiseCount(String position) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM range_actions a JOIN ranges r ON r.id = a.range_id
                JOIN positions p ON p.id = r.hero_position_id WHERE p.name = ? AND a.action = 'raise'""", Integer.class, position);
        return count == null ? 0 : count;
    }

    private void rebuild(String... locations) {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations(locations)
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();
    }
}
