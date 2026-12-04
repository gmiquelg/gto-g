package com.gtog.study;

public record RangeActionResponse(Long id, Long rangeId, Integer handId, Action action, Double frequency) {

    static RangeActionResponse from(RangeAction rangeAction) {
        return new RangeActionResponse(
                rangeAction.getId(),
                rangeAction.getRangeId(),
                rangeAction.getHandId(),
                rangeAction.getAction(),
                rangeAction.getFrequency());
    }
}
