package com.gtog.study;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.gtog.common.error.BadRequestException;
import com.gtog.common.error.NotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RangeServiceTest {

    @Mock
    private RangeRepository rangeRepository;

    @Mock
    private RangeActionRepository rangeActionRepository;

    @InjectMocks
    private RangeService rangeService;

    @Test
    void findsRangesOfAHeroPosition() {
        when(rangeRepository.findByHeroPositionIdOrderBySortOrderAsc(3L))
                .thenReturn(List.of(new Range(3L, null, "RFI", "Raise first in", 1)));

        assertThat(rangeService.findRanges(3L))
                .singleElement()
                .extracting(RangeResponse::situationType)
                .isEqualTo("RFI");
    }

    @Test
    void findsAllRangesWithoutFilter() {
        when(rangeRepository.findAllByOrderBySortOrderAsc()).thenReturn(List.of());

        assertThat(rangeService.findRanges(null)).isEmpty();
        verify(rangeRepository, never()).findByHeroPositionIdOrderBySortOrderAsc(null);
    }

    @Test
    void actionsOfUnknownRangeAreNotFound() {
        when(rangeRepository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> rangeService.findActions(9L)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(rangeActionRepository);
    }

    @Test
    void replacesHandActionsDeletingBeforeSaving() {
        when(rangeRepository.existsById(1L)).thenReturn(true);
        when(rangeActionRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<RangeActionResponse> saved = rangeService.replaceHandActions(
                1L, 14, List.of(new RangeActionRequest(Action.RAISE, 60.0), new RangeActionRequest(Action.FOLD, 40.0)));

        assertThat(saved).extracting(RangeActionResponse::action).containsExactly(Action.RAISE, Action.FOLD);
        assertThat(saved).allSatisfy(action -> {
            assertThat(action.rangeId()).isEqualTo(1L);
            assertThat(action.handId()).isEqualTo(14);
        });
        InOrder order = inOrder(rangeActionRepository);
        order.verify(rangeActionRepository).deleteHandActions(1L, 14);
        order.verify(rangeActionRepository).saveAll(anyList());
    }

    @Test
    void rejectsFrequenciesThatDoNotSumTo100() {
        when(rangeRepository.existsById(1L)).thenReturn(true);

        assertThatThrownBy(() -> rangeService.replaceHandActions(
                        1L,
                        14,
                        List.of(new RangeActionRequest(Action.RAISE, 60.0), new RangeActionRequest(Action.CALL, 30.0))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("sum to 100");
        verifyNoInteractions(rangeActionRepository);
    }

    @Test
    void rejectsRepeatedActions() {
        when(rangeRepository.existsById(1L)).thenReturn(true);

        assertThatThrownBy(() -> rangeService.replaceHandActions(
                        1L,
                        14,
                        List.of(new RangeActionRequest(Action.CALL, 50.0), new RangeActionRequest(Action.CALL, 50.0))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("repeated");
    }

    @Test
    void savingIntoUnknownRangeIsNotFound() {
        when(rangeRepository.existsById(5L)).thenReturn(false);

        assertThatThrownBy(() ->
                        rangeService.replaceHandActions(5L, 1, List.of(new RangeActionRequest(Action.FOLD, 100.0))))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void acceptsDecimalFrequencies() {
        when(rangeRepository.existsById(1L)).thenReturn(true);
        when(rangeActionRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<RangeActionResponse> saved = rangeService.replaceHandActions(
                1L,
                2,
                List.of(
                        new RangeActionRequest(Action.RAISE, 33.3),
                        new RangeActionRequest(Action.CALL, 33.3),
                        new RangeActionRequest(Action.FOLD, 33.4)));

        assertThat(saved).hasSize(3);
    }
}
