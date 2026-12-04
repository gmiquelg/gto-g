package com.gtog.position;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/positions")
public class PositionController {

    private final PositionService positionService;

    public PositionController(PositionService positionService) {
        this.positionService = positionService;
    }

    /** The 6-max positions unless another table size is asked for (the Trainer uses the default). */
    @GetMapping
    public List<PositionResponse> getPositions(@RequestParam(defaultValue = "6") int tableSize) {
        return positionService.findByTableSize(tableSize);
    }
}
