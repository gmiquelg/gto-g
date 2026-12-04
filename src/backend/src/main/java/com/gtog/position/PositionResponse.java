package com.gtog.position;

public record PositionResponse(Long id, String name, Integer order) {

    static PositionResponse from(Position position) {
        return new PositionResponse(position.getId(), position.getName(), position.getSortOrder());
    }
}
