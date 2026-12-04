package com.gtog.common.error;

/** Error body returned by every endpoint: {@code {"detail": "..."}}. */
public record ErrorResponse(String detail) {}
