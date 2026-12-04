package com.gtog.spot;

/** A format for the selectors; {@code available} is false while it is "coming soon". */
public record FormatResponse(
        String code, String gameType, int tableSize, double stackBb, double anteBb, String source, boolean available) {

    static FormatResponse from(SpotRepository.Format format) {
        return new FormatResponse(
                format.code(),
                format.gameType(),
                format.tableSize(),
                format.stackBb().doubleValue(),
                format.anteBb().doubleValue(),
                format.source(),
                format.available());
    }
}
