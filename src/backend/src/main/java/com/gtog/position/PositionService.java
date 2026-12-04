package com.gtog.position;

import com.gtog.common.error.BadRequestException;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PositionService {

    private final PositionRepository positionRepository;

    public PositionService(PositionRepository positionRepository) {
        this.positionRepository = positionRepository;
    }

    /** The table sizes with positions. */
    static final Set<Integer> TABLE_SIZES = Set.of(6, 9);

    /** The positions of a table in action order (first to act first, BB last). */
    @Transactional(readOnly = true)
    public List<PositionResponse> findByTableSize(int tableSize) {
        if (!TABLE_SIZES.contains(tableSize)) {
            throw new BadRequestException("tableSize must be 6 or 9");
        }
        return positionRepository.findByTableSizeOrderBySortOrderAsc(tableSize).stream()
                .map(PositionResponse::from)
                .toList();
    }
}
