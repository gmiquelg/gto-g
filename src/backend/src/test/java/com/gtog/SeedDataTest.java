package com.gtog;

import static org.assertj.core.api.Assertions.assertThat;

import com.gtog.common.TestDatabaseConfiguration;
import com.gtog.spot.ActionKind;
import com.gtog.spot.SpotChecker;
import com.gtog.spot.SpotRepository;
import com.gtog.spot.SpotRepository.Format;
import com.gtog.spot.SpotRepository.StoredAction;
import com.gtog.spot.SpotRepository.StoredSpot;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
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
 *
 * <p>The seed holds whole trees (about 50,000 spots), so it is applied once for the class, not before each test. The
 * tests only read it, except the one that rebuilds the database up to version 2.1, which runs last.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SeedDataTest {

    private static final int HAND_COUNT = 169;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeAll
    void applySeed() {
        rebuild("classpath:db/migration", "classpath:db/seed");
    }

    @AfterAll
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
    void solvedOpenRangesWidenFromEarlyToLatePosition() {
        Map<String, StoredSpot> firstIn = firstInSpots();
        // Hand IDs: 1 = AA, 169 = 32o. The first choice is fold, in tenths of a percent.
        assertThat(firstIn.get("LJ").strategy()[0][0]).isZero();
        // At least 99 % fold: the solve can leave a trace of noise on hands it never plays.
        assertThat(firstIn.get("LJ").strategy()[168][0]).isGreaterThanOrEqualTo(990);
        assertThat(openShare(firstIn.get("LJ")))
                .isLessThan(openShare(firstIn.get("HJ")))
                .isLessThan(openShare(firstIn.get("CO")))
                .isLessThan(openShare(firstIn.get("BTN")));
    }

    @Test
    void theTournamentBigBlindFoldsWeakHandsAgainstAnEarlyOpen() {
        // Realization v4 and v5 (V3_18 onwards): the big-blind ante makes the call cheap, but trash no longer defends.
        SpotRepository spots = spotRepository();
        StoredSpot bigBlind = spots
                .findSpots(spots.findFormat("mtt-6max-100bb").orElseThrow().id())
                .stream()
                .filter(spot -> spot.path().equals("LJ:R2.2 HJ:F CO:F BTN:F SB:F"))
                .findFirst()
                .orElseThrow();
        // Hand ID 169 = 32o; the first choice is fold.
        assertThat(bigBlind.strategy()[168][0]).isEqualTo(1000);
        assertThat(openShare(bigBlind)).isLessThan(HAND_COUNT * 1000L * 3 / 4);
    }

    @Test
    void cashStoresEveryLineOfTheTreeWithHowOftenItIsReached() {
        // V3_50: the whole cash tree (sizes and rake of the reference solutions, no all-in before the 4-bet), so every
        // choice in Study leads to a spot.
        List<StoredSpot> spots = cashSpots();
        assertThat(spots).hasSize(6468);
        assertThat(spots).allSatisfy(spot -> assertThat(spot.reach()).isNotNull());
        assertThat(spots.getFirst().reach()).isEqualTo(1.0);
        // Only 83 are played at least 0.1 % of the time; the rest are the rare lines Study flags.
        assertThat(spots).filteredOn(spot -> spot.reach() >= 0.001).hasSize(83);
        // The opens offer no all-in; facing a 4-bet it is the only raise.
        assertThat(spots.getFirst().actions())
                .extracting(StoredAction::kind)
                .containsExactly(ActionKind.FOLD, ActionKind.RAISE);
    }

    @Test
    void theTournamentsStoreWholeTreesExceptTheDeepNineMaxOnes() {
        // V3_41–V3_48: every spot of the 6-max trees and of 9-max at 15–30 BB; 9-max at 50 and 100 BB (124,021 spots
        // each) keep only the spots reached at least 0.1 % of the time (V3_38, V3_39).
        SpotRepository spots = spotRepository();
        Map<String, Integer> expected = Map.of(
                "mtt-6max-100bb", 7772,
                "mtt-6max-50bb", 7772,
                "mtt-6max-30bb", 1741,
                "mtt-6max-20bb", 390,
                "mtt-6max-15bb", 390,
                "mtt-9max-30bb", 19257,
                "mtt-9max-20bb", 2808,
                "mtt-9max-15bb", 2808,
                "mtt-9max-100bb", 348,
                "mtt-9max-50bb", 327);
        expected.forEach((code, count) -> {
            List<StoredSpot> stored =
                    spots.findSpots(spots.findFormat(code).orElseThrow().id());
            assertThat(stored).as(code).hasSize(count);
            assertThat(stored)
                    .as(code)
                    .allSatisfy(spot -> assertThat(spot.reach()).isNotNull());
        });
    }

    @Test
    @Order(Integer.MAX_VALUE)
    void movesTheOpenRangesToTheFirstInSpotsWithTheSameFrequencies() {
        // Rebuilds the database up to version 2.1, so it runs after the tests that read the whole seed.
        // The old ranges exist only up to version 2.1, which copies them into the spots; version 3 drops them.
        rebuildUpTo("2.1", "classpath:db/migration", "classpath:db/seed");
        List<StoredSpot> stored = cashSpots();

        assertThat(stored)
                .extracting(spot -> spot.actor() + " '" + spot.path() + "'")
                .containsExactly(
                        "LJ ''", "HJ 'LJ:F'", "CO 'LJ:F HJ:F'", "BTN 'LJ:F HJ:F CO:F'", "SB 'LJ:F HJ:F CO:F BTN:F'");
        assertThat(stored).allSatisfy(spot -> {
            assertThat(spot.actions())
                    .extracting(StoredAction::kind)
                    .containsExactly(ActionKind.FOLD, ActionKind.RAISE);
            for (int handId = 1; handId <= HAND_COUNT; handId++) {
                int raise = oldActionOf(spot.actor(), handId).equals("raise") ? 1000 : 0;
                assertThat(spot.strategy()[handId - 1])
                        .as(spot.actor() + " hand " + handId)
                        .containsExactly(1000 - raise, raise);
            }
        });
        assertThat(stored.getLast().actions().getLast().sizeBb()).isEqualByComparingTo("3");
    }

    @Test
    void dropsTheOldRangeTables() {
        assertThat(jdbc.queryForList(
                        "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()",
                        String.class))
                .doesNotContain("ranges", "range_actions")
                .contains("formats", "spots", "spot_actions");
    }

    @Test
    void everyFormatsSpotsPassTheChecks() {
        SpotRepository spots = spotRepository();
        List<Format> formats = spots.findFormats();

        assertThat(formats).hasSize(17);
        for (Format format : formats) {
            assertThat(SpotChecker.check(format, positionNames(format.tableSize()), spots.findSpots(format.id())))
                    .as(format.code())
                    .isEmpty();
        }
        // Every format is solved and has spots (phase 5 of the solver task).
        assertThat(formats).filteredOn(Format::available).hasSize(17);
        assertThat(formats).allSatisfy(format -> assertThat(format.source()).isEqualTo("solved"));
    }

    private List<String> positionNames(int tableSize) {
        return jdbc.queryForList(
                "SELECT name FROM positions WHERE table_size = ? ORDER BY sort_order", String.class, tableSize);
    }

    private SpotRepository spotRepository() {
        return new SpotRepository(jdbc, JsonMapper.builder().build());
    }

    private List<StoredSpot> cashSpots() {
        SpotRepository spots = spotRepository();
        return spots.findSpots(spots.findFormat("cash-6max-100bb").orElseThrow().id());
    }

    /** The cash spots where everyone before the actor folded. */
    private Map<String, StoredSpot> firstInSpots() {
        return cashSpots().stream()
                .filter(spot ->
                        Arrays.stream(spot.path().split(" ")).allMatch(step -> step.isEmpty() || step.endsWith(":F")))
                .collect(Collectors.toMap(StoredSpot::actor, Function.identity()));
    }

    /** How much of the strategy is not a fold, summed over the 169 hands (not weighted by combos). */
    private static long openShare(StoredSpot spot) {
        return Arrays.stream(spot.strategy()).mapToLong(hand -> 1000 - hand[0]).sum();
    }

    private String oldActionOf(String position, int handId) {
        return jdbc.queryForObject("""
                SELECT a.action FROM range_actions a JOIN ranges r ON r.id = a.range_id
                JOIN positions p ON p.id = r.hero_position_id WHERE p.table_size = 6 AND p.name = ? AND a.hand_id = ?""", String.class, position, handId);
    }

    private void rebuild(String... locations) {
        rebuildUpTo("latest", locations);
    }

    private void rebuildUpTo(String target, String... locations) {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations(locations)
                .target(target)
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();
    }
}
