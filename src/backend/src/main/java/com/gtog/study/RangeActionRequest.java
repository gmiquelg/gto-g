package com.gtog.study;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** One action of a hand. Other fields sent by the client (handId, rangeId) are ignored: the path defines them. */
public record RangeActionRequest(
        @NotNull(message = "action is required") Action action,

        @NotNull(message = "frequency is required")
        @DecimalMin(value = "0", message = "frequency must be between 0 and 100")
        @DecimalMax(value = "100", message = "frequency must be between 0 and 100")
        Double frequency) {}
