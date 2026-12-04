package com.gtog.study;

public record RangeResponse(
        Long id, Long heroPositionId, Long villainPositionId, String situationType, String description, Integer order) {

    static RangeResponse from(Range range) {
        return new RangeResponse(
                range.getId(),
                range.getHeroPositionId(),
                range.getVillainPositionId(),
                range.getSituationType(),
                range.getDescription(),
                range.getSortOrder());
    }
}
