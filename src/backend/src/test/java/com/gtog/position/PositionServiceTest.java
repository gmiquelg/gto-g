package com.gtog.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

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
    void mapsPositionsInRepositoryOrder() {
        when(positionRepository.findAllByOrderBySortOrderAsc())
                .thenReturn(List.of(new Position("UTG", 1), new Position("BB", 6)));

        List<PositionResponse> positions = positionService.findAll();

        assertThat(positions).extracting(PositionResponse::name).containsExactly("UTG", "BB");
        assertThat(positions).extracting(PositionResponse::order).containsExactly(1, 6);
    }
}
