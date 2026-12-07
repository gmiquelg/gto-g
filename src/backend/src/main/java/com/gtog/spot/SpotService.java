package com.gtog.spot;

import com.gtog.common.error.BadRequestException;
import com.gtog.common.error.NotFoundException;
import com.gtog.spot.SpotRepository.Format;
import com.gtog.spot.SpotRepository.StoredAction;
import com.gtog.spot.SpotRepository.StoredSpot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class SpotService {

    private static final double TENTHS = 10.0;

    private final SpotRepository spotRepository;

    public SpotService(SpotRepository spotRepository) {
        this.spotRepository = spotRepository;
    }

    public List<FormatResponse> findFormats() {
        return spotRepository.findFormats().stream().map(FormatResponse::from).toList();
    }

    /** The spot reached by {@code path} in the format {@code code}; the empty path is the first spot of the hand. */
    public SpotResponse findSpot(String code, String path) {
        Format format = spotRepository
                .findFormat(code)
                .orElseThrow(() -> new NotFoundException("Format " + code + " not found"));
        if (!format.available()) {
            throw new NotFoundException("Format " + code + " has no spots yet (coming soon)");
        }
        String canonical;
        try {
            canonical = SpotPath.print(SpotPath.parse(path));
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Invalid path: " + exception.getMessage());
        }
        StoredSpot spot = spotRepository
                .findSpot(format.id(), canonical)
                .orElseThrow(() -> new NotFoundException("Spot '" + canonical + "' not found in " + code));

        List<String> childPaths = spot.actions().stream()
                .map(action -> SpotPath.append(canonical, step(spot.actor(), action)))
                .toList();
        Set<String> existing = spotRepository.findExistingPaths(format.id(), childPaths);
        List<SpotResponse.Choice> choices = new ArrayList<>();
        for (int index = 0; index < spot.actions().size(); index++) {
            StoredAction action = spot.actions().get(index);
            String childPath = childPaths.get(index);
            choices.add(new SpotResponse.Choice(
                    action.kind(),
                    action.sizeBb() == null ? null : action.sizeBb().doubleValue(),
                    existing.contains(childPath) ? childPath : null));
        }
        return new SpotResponse(
                code,
                canonical,
                spot.actor(),
                spot.potBb().doubleValue(),
                spot.toCallBb().doubleValue(),
                spot.reach(),
                choices,
                Arrays.stream(spot.strategy())
                        .map(hand -> Arrays.stream(hand)
                                .mapToDouble(value -> value / TENTHS)
                                .toArray())
                        .toList());
    }

    /** How a choice is written in a path: only raises carry their size. */
    private static SpotPath.Step step(String actor, StoredAction action) {
        return new SpotPath.Step(actor, action.kind(), action.kind() == ActionKind.RAISE ? action.sizeBb() : null);
    }
}
