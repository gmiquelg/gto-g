package com.gtog.spot;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only default ranges: the formats and one spot per request (small payloads, cached with an ETag). */
@RestController
@RequestMapping("/api/formats")
public class FormatController {

    private final SpotService spotService;

    public FormatController(SpotService spotService) {
        this.spotService = spotService;
    }

    @GetMapping
    public List<FormatResponse> getFormats() {
        return spotService.findFormats();
    }

    /** {@code path} like {@code LJ:F HJ:R2.5}; empty or missing for the first spot. Encode "+" (UTG+1) as %2B. */
    @GetMapping("/{code}/spot")
    public SpotResponse getSpot(@PathVariable String code, @RequestParam(defaultValue = "") String path) {
        return spotService.findSpot(code, path);
    }
}
