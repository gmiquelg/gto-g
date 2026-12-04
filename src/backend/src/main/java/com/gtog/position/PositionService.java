package com.gtog.position;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PositionService {

    private final PositionRepository positionRepository;

    public PositionService(PositionRepository positionRepository) {
        this.positionRepository = positionRepository;
    }

    @Transactional(readOnly = true)
    public List<PositionResponse> findAll() {
        return positionRepository.findAllByOrderBySortOrderAsc().stream()
                .map(PositionResponse::from)
                .toList();
    }
}
