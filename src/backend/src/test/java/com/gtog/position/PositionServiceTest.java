package com.gtog.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.gtog.common.error.BadRequestException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PositionServiceTest {

    @Mock
    private PositionRepository positionRepository;

    @InjectMocks
    private PositionService positionService;

    @Test
    void mapsThePositionsOfTheTableInRepositoryOrder() {
        when(positionRepository.findByTableSizeOrderBySortOrderAsc(9))
                .thenReturn(List.of(new Position("UTG", 9, 1), new Position("BB", 9, 9)));

        List<PositionResponse> positions = positionService.findByTableSize(9);

        assertThat(positions).extracting(PositionResponse::name).containsExactly("UTG", "BB");
        assertThat(positions).extracting(PositionResponse::order).containsExactly(1, 9);
    }

    @Test
    void rejectsATableSizeWithoutPositions() {
        assertThatThrownBy(() -> positionService.findByTableSize(7))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("tableSize must be 6 or 9");
    }
}
