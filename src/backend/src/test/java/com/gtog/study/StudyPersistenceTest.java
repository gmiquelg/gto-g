package com.gtog.study;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gtog.common.TestDatabaseConfiguration;
import com.gtog.position.Position;
import com.gtog.position.PositionRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

/** Runs against the real MySQL test database (compose service db-test) with the Flyway schema. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestDatabaseConfiguration.class, RangeService.class})
class StudyPersistenceTest {

    @Autowired
    private PositionRepository positionRepository;

    @Autowired
    private RangeRepository rangeRepository;

    @Autowired
    private RangeActionRepository rangeActionRepository;

    @Autowired
    private RangeService rangeService;

    private Position utg;
    private Position btn;

    @BeforeEach
    void createPositions() {
        btn = positionRepository.save(new Position("BTN", 6, 4));
        utg = positionRepository.save(new Position("LJ", 6, 1));
    }

    @Test
    void returnsPositionsBySortOrder() {
        positionRepository.save(new Position("UTG", 9, 1));

        assertThat(positionRepository.findByTableSizeOrderBySortOrderAsc(6))
                .extracting(Position::getName)
                .containsExactly("LJ", "BTN");
    }

    @Test
    void filtersRangesByHeroPositionInSortOrder() {
        rangeRepository.save(new Range(utg.getId(), btn.getId(), "VS_3BET", "vs BTN 3-bet", 2));
        rangeRepository.save(new Range(utg.getId(), null, "RFI", "Raise first in", 1));
        rangeRepository.save(new Range(btn.getId(), null, "RFI", "Raise first in", 1));

        assertThat(rangeRepository.findByHeroPositionIdOrderBySortOrderAsc(utg.getId()))
                .extracting(Range::getSituationType)
                .containsExactly("RFI", "VS_3BET");
    }

    @Test
    void replacesTheActionsOfOneHandOnly() {
        Range range = rangeRepository.save(new Range(utg.getId(), null, "RFI", null, 1));
        rangeActionRepository.save(new RangeAction(range.getId(), 1, Action.RAISE, 100.0));
        rangeActionRepository.save(new RangeAction(range.getId(), 14, Action.RAISE, 50.0));
        rangeActionRepository.save(new RangeAction(range.getId(), 14, Action.FOLD, 50.0));

        rangeService.replaceHandActions(
                range.getId(),
                14,
                List.of(new RangeActionRequest(Action.RAISE, 75.0), new RangeActionRequest(Action.FOLD, 25.0)));

        assertThat(rangeActionRepository.findByRangeIdAndHandId(range.getId(), 14))
                .extracting(RangeAction::getAction, RangeAction::getFrequency)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(Action.RAISE, 75.0),
                        org.assertj.core.groups.Tuple.tuple(Action.FOLD, 25.0));
        assertThat(rangeActionRepository.findByRangeIdAndHandId(range.getId(), 1))
                .singleElement()
                .extracting(RangeAction::getFrequency)
                .isEqualTo(100.0);
    }

    @Test
    void storesActionsAsLowercaseText() {
        Range range = rangeRepository.save(new Range(utg.getId(), null, "RFI", null, 1));
        rangeActionRepository.saveAndFlush(new RangeAction(range.getId(), 5, Action.CALL, 100.0));

        assertThat(rangeActionRepository.findByRangeIdOrderByHandIdAscIdAsc(range.getId()))
                .singleElement()
                .extracting(RangeAction::getAction)
                .isEqualTo(Action.CALL);
    }

    @Test
    void rejectsDuplicateActionForTheSameHand() {
        Range range = rangeRepository.save(new Range(utg.getId(), null, "RFI", null, 1));
        rangeActionRepository.saveAndFlush(new RangeAction(range.getId(), 3, Action.RAISE, 100.0));

        assertThatThrownBy(() ->
                        rangeActionRepository.saveAndFlush(new RangeAction(range.getId(), 3, Action.RAISE, 100.0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsRangeWithUnknownPosition() {
        assertThatThrownBy(() -> rangeRepository.saveAndFlush(new Range(999_999L, null, "RFI", null, 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsHandIdOutsideTheGrid() {
        Range range = rangeRepository.save(new Range(utg.getId(), null, "RFI", null, 1));

        assertThatThrownBy(() ->
                        rangeActionRepository.saveAndFlush(new RangeAction(range.getId(), 170, Action.FOLD, 100.0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
