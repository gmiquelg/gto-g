package com.gtog.study;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/study/ranges")
public class RangeController {

    private final RangeService rangeService;

    public RangeController(RangeService rangeService) {
        this.rangeService = rangeService;
    }

    @GetMapping
    public List<RangeResponse> getRanges(@RequestParam(required = false) Long heroPositionId) {
        return rangeService.findRanges(heroPositionId);
    }

    @GetMapping("/{rangeId}/actions")
    public List<RangeActionResponse> getActions(@PathVariable Long rangeId) {
        return rangeService.findActions(rangeId);
    }

    @PutMapping("/{rangeId}/hands/{handId}/actions")
    public List<RangeActionResponse> replaceHandActions(
            @PathVariable Long rangeId,
            @PathVariable
                    @Min(value = HandIds.MIN, message = "handId must be between 1 and 169")
                    @Max(value = HandIds.MAX, message = "handId must be between 1 and 169")
                    Integer handId,
            @RequestBody @NotEmpty(message = "at least one action is required")
                    List<@Valid RangeActionRequest> actions) {
        return rangeService.replaceHandActions(rangeId, handId, actions);
    }
}
