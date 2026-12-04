package com.gtog.study;

import com.gtog.common.error.BadRequestException;
import com.gtog.common.error.NotFoundException;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RangeService {

    static final double TOTAL_FREQUENCY = 100.0;
    private static final double TOLERANCE = 0.001;

    private final RangeRepository rangeRepository;
    private final RangeActionRepository rangeActionRepository;

    public RangeService(RangeRepository rangeRepository, RangeActionRepository rangeActionRepository) {
        this.rangeRepository = rangeRepository;
        this.rangeActionRepository = rangeActionRepository;
    }

    @Transactional(readOnly = true)
    public List<RangeResponse> findRanges(Long heroPositionId) {
        List<Range> ranges = heroPositionId == null
                ? rangeRepository.findAllByOrderBySortOrderAsc()
                : rangeRepository.findByHeroPositionIdOrderBySortOrderAsc(heroPositionId);
        return ranges.stream().map(RangeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RangeActionResponse> findActions(Long rangeId) {
        requireRange(rangeId);
        return rangeActionRepository.findByRangeIdOrderByHandIdAscIdAsc(rangeId).stream()
                .map(RangeActionResponse::from)
                .toList();
    }

    /** Replaces all the actions of one hand in one range. */
    @Transactional
    public List<RangeActionResponse> replaceHandActions(
            Long rangeId, Integer handId, List<RangeActionRequest> actions) {
        requireRange(rangeId);
        validate(actions);

        rangeActionRepository.deleteHandActions(rangeId, handId);
        List<RangeAction> saved = rangeActionRepository.saveAll(actions.stream()
                .map(action -> new RangeAction(rangeId, handId, action.action(), action.frequency()))
                .toList());
        return saved.stream().map(RangeActionResponse::from).toList();
    }

    private void requireRange(Long rangeId) {
        if (!rangeRepository.existsById(rangeId)) {
            throw new NotFoundException("Range " + rangeId + " not found");
        }
    }

    private static void validate(List<RangeActionRequest> actions) {
        Set<Action> seen = EnumSet.noneOf(Action.class);
        double total = 0;
        for (RangeActionRequest request : actions) {
            if (!seen.add(request.action())) {
                throw new BadRequestException("Action " + request.action().value() + " is repeated");
            }
            total += request.frequency();
        }
        if (Math.abs(total - TOTAL_FREQUENCY) > TOLERANCE) {
            throw new BadRequestException("Frequencies must sum to 100, got " + total);
        }
    }
}
