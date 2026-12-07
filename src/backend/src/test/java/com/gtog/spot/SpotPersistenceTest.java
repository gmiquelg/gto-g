package com.gtog.spot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gtog.common.TestDatabaseConfiguration;
import com.gtog.common.error.BadRequestException;
import com.gtog.common.error.NotFoundException;
import com.gtog.spot.SpotRepository.StoredAction;
import com.gtog.spot.SpotRepository.StoredSpot;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.json.JsonMapper;

/** Stores a small tree in the real MySQL test database (Flyway schema) and reads it back through the service. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({
    TestDatabaseConfiguration.class,
    SpotRepository.class,
    SpotService.class,
    SpotPersistenceTest.JsonConfiguration.class
})
class SpotPersistenceTest {

    private static final String CASH = "cash-6max-100bb";

    @TestConfiguration(proxyBeanMethods = false)
    static class JsonConfiguration {
        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }
    }

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SpotRepository spotRepository;

    @Autowired
    private SpotService spotService;

    @BeforeEach
    void storeTheSmallTree() {
        List<String> positions = SpotCheckerTest.SIX_MAX;
        for (int index = 0; index < positions.size(); index++) {
            jdbc.update(
                    "INSERT INTO positions (name, table_size, sort_order) VALUES (?, 6, ?)",
                    positions.get(index),
                    index + 1);
        }
        SpotCheckerTest.smallTree().forEach(this::insert);
    }

    @Test
    void readsBackTheSameTreeAndItPassesTheChecks() {
        long formatId = spotRepository.findFormat(CASH).orElseThrow().id();
        List<StoredSpot> stored = spotRepository.findSpots(formatId);

        assertThat(stored)
                .extracting(StoredSpot::path)
                .containsExactly("", "LJ:R2.5", "LJ:R2.5 HJ:R7.5", "LJ:R2.5 HJ:R7.5 CO:A");
        assertThat(stored.get(1).actions())
                .extracting(StoredAction::kind)
                .containsExactly(ActionKind.FOLD, ActionKind.CALL, ActionKind.RAISE);
        assertThat(stored.get(1).strategy())
                .isDeepEqualTo(SpotCheckerTest.smallTree().get(1).strategy());
        assertThat(SpotChecker.check(spotRepository.findFormat(CASH).orElseThrow(), SpotCheckerTest.SIX_MAX, stored))
                .isEmpty();
    }

    @Test
    void listsEveryFormatAndOnlyThoseWithSpotsAreAvailable() {
        List<FormatResponse> formats = spotService.findFormats();

        assertThat(formats).hasSize(17);
        assertThat(formats.getFirst()).isEqualTo(new FormatResponse(CASH, "cash", 6, 100, 0, "approximate", true));
        assertThat(formats.subList(1, 17))
                .allSatisfy(format -> assertThat(format.available()).isFalse());
        assertThat(formats).filteredOn(format -> format.tableSize() == 9).hasSize(8);
    }

    @Test
    void returnsASpotWithTheChoicesThatLeadToStoredSpots() {
        SpotResponse spot = spotService.findSpot(CASH, "LJ:R2.5");

        assertThat(spot.actor()).isEqualTo("HJ");
        assertThat(spot.potBb()).isEqualTo(4);
        assertThat(spot.toCallBb()).isEqualTo(2.5);
        assertThat(spot.actions())
                .containsExactly(
                        new SpotResponse.Choice(ActionKind.FOLD, null, null),
                        new SpotResponse.Choice(ActionKind.CALL, 2.5, null),
                        new SpotResponse.Choice(ActionKind.RAISE, 7.5, "LJ:R2.5 HJ:R7.5"));
        assertThat(spot.strategy())
                .hasSize(169)
                .allSatisfy(hand -> assertThat(hand).containsExactly(100, 0, 0));
        assertThat(spotService.findSpot(CASH, "").actions().get(1).childPath()).isEqualTo("LJ:R2.5");
        // The approximate spots have no reach; a solved spot carries its own.
        assertThat(spot.reach()).isNull();
        jdbc.update("UPDATE spots SET reach = 0.000004 WHERE path = 'LJ:R2.5'");
        assertThat(spotService.findSpot(CASH, "LJ:R2.5").reach()).isEqualTo(0.000004);
    }

    @Test
    void reportsUnknownFormatsAndSpotsAndMalformedPaths() {
        assertThatThrownBy(() -> spotService.findSpot("cash-2max", ""))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Format cash-2max not found");
        assertThatThrownBy(() -> spotService.findSpot("mtt-9max-20bb", ""))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Format mtt-9max-20bb has no spots yet (coming soon)");
        assertThatThrownBy(() -> spotService.findSpot(CASH, "LJ:F"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Spot 'LJ:F' not found in " + CASH);
        assertThatThrownBy(() -> spotService.findSpot(CASH, "LJ:R2.50"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid path: Step 'LJ:R2.50' needs a size like R2.5");
    }

    @Test
    void theDatabaseRejectsDuplicatesAndIncompleteStrategies() {
        StoredSpot root = SpotCheckerTest.smallTree().getFirst();
        assertThatThrownBy(() -> insert(root)).isInstanceOf(DataIntegrityViolationException.class);

        StoredSpot short168 = new StoredSpot(
                0, "LJ:F", "HJ", root.potBb(), root.toCallBb(), null, List.of(), Arrays.copyOf(root.strategy(), 168));
        // Spring reports MySQL check constraints as an uncategorized error; the constraint name says which rule.
        assertThatThrownBy(() -> insert(short168))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("ck_spots_strategy_hands");
    }

    /** Inserts a spot the way a data migration does. */
    private void insert(StoredSpot spot) {
        jdbc.update(
                """
                INSERT INTO spots (format_id, path, actor_position_id, pot_bb, to_call_bb, reach, strategy)
                SELECT f.id, ?, p.id, ?, ?, NULL, CAST(? AS JSON)
                FROM formats f JOIN positions p ON p.table_size = f.table_size AND p.name = ?
                WHERE f.code = ?""",
                spot.path(),
                spot.potBb(),
                spot.toCallBb(),
                Arrays.deepToString(spot.strategy()),
                spot.actor(),
                CASH);
        Long id = jdbc.queryForObject("SELECT id FROM spots WHERE path = ?", Long.class, spot.path());
        for (int index = 0; index < spot.actions().size(); index++) {
            StoredAction action = spot.actions().get(index);
            jdbc.update(
                    "INSERT INTO spot_actions (spot_id, action_order, kind, size_bb) VALUES (?, ?, ?, ?)",
                    id,
                    index + 1,
                    action.kind().value(),
                    action.sizeBb());
        }
    }
}
