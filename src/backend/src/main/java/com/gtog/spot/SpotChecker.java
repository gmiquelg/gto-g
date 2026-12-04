package com.gtog.spot;

import com.gtog.spot.SpotRepository.Format;
import com.gtog.spot.SpotRepository.StoredAction;
import com.gtog.spot.SpotRepository.StoredSpot;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Checks the spots of a format against the preflop rules, so bad data fails the tests before it reaches a database:
 * the path is legal and its actor is the player to act; the pot and the amount to call match; the parent spot exists
 * and offers the action that leads here; the choices are legal and in order; the strategy has 169 hands, one value
 * per choice, each hand summing to 1000.
 */
public final class SpotChecker {

    static final int HAND_COUNT = 169;
    static final int TOTAL = 1000;

    /** Choices are stored in this order: fold, check, call, raises from small to big, all-in. */
    private static final Comparator<StoredAction> ACTION_ORDER = Comparator.comparing(StoredAction::kind)
            .thenComparing(StoredAction::sizeBb, Comparator.nullsFirst(Comparator.naturalOrder()));

    private SpotChecker() {}

    /** Every problem found, each naming its spot; empty when the format's data is valid. */
    public static List<String> check(Format format, List<String> positions, List<StoredSpot> spots) {
        Map<String, StoredSpot> byPath =
                spots.stream().collect(Collectors.toMap(StoredSpot::path, Function.identity()));
        List<String> problems = new ArrayList<>();
        for (StoredSpot spot : spots) {
            for (String problem : checkSpot(format, positions, spot, byPath)) {
                problems.add(format.code() + " '" + spot.path() + "': " + problem);
            }
        }
        return problems;
    }

    private static List<String> checkSpot(
            Format format, List<String> positions, StoredSpot spot, Map<String, StoredSpot> byPath) {
        List<SpotPath.Step> steps;
        PreflopState state;
        try {
            steps = SpotPath.parse(spot.path());
            state = PreflopState.replay(positions, format.stackBb(), format.anteBb(), steps);
        } catch (IllegalArgumentException exception) {
            return List.of(exception.getMessage());
        }
        if (state.actor() == null) {
            return List.of("the betting is over after this path, so there is no spot");
        }

        List<String> problems = new ArrayList<>();
        if (!state.actor().equals(spot.actor())) {
            problems.add("the actor is " + spot.actor() + " but " + state.actor() + " is to act");
        }
        expectAmount(problems, "pot", spot.potBb(), state.pot());
        expectAmount(problems, "to call", spot.toCallBb(), state.toCall());
        checkParent(problems, spot, steps, byPath);
        checkActions(problems, spot.actions(), state);
        checkStrategy(problems, spot.strategy(), spot.actions().size());
        return problems;
    }

    private static void checkParent(
            List<String> problems, StoredSpot spot, List<SpotPath.Step> steps, Map<String, StoredSpot> byPath) {
        if (steps.isEmpty()) {
            return;
        }
        SpotPath.Step last = steps.getLast();
        StoredSpot parent = byPath.get(SpotPath.print(steps.subList(0, steps.size() - 1)));
        if (parent == null) {
            problems.add("the spot before it is missing");
        } else if (parent.actions().stream().noneMatch(action -> leadsTo(action, last))) {
            problems.add("the spot before it has no choice '" + last + "'");
        }
    }

    /** True if {@code action} is the choice written as {@code step} in a path. */
    static boolean leadsTo(StoredAction action, SpotPath.Step step) {
        return action.kind() == step.kind()
                && (step.raiseTo() == null || step.raiseTo().compareTo(action.sizeBb()) == 0);
    }

    private static void checkActions(List<String> problems, List<StoredAction> actions, PreflopState state) {
        if (actions.isEmpty()) {
            problems.add("it has no choices");
            return;
        }
        Set<StoredAction> seen = new HashSet<>();
        for (StoredAction action : actions) {
            if (!seen.add(normalized(action))) {
                problems.add("the choice " + describe(action) + " is repeated");
            }
            String problem = illegal(action, state);
            if (problem != null) {
                problems.add("the choice " + describe(action) + ": " + problem);
            }
        }
        if (!actions.equals(actions.stream().sorted(ACTION_ORDER).toList())) {
            problems.add("the choices are not in order (fold, check, call, raises by size, all-in)");
        }
    }

    /** Why {@code action} is not a legal choice in {@code state}, or null when it is. */
    private static String illegal(StoredAction action, PreflopState state) {
        BigDecimal expectedSize = switch (action.kind()) {
            case FOLD, CHECK -> null;
            case CALL -> state.callTotal();
            case ALLIN -> state.allInTotal();
            case RAISE -> action.sizeBb();
        };
        if (expectedSize == null ? action.sizeBb() != null : !sameAmount(action.sizeBb(), expectedSize)) {
            return "its size should be " + (expectedSize == null ? "empty" : SpotPath.format(expectedSize));
        }
        try {
            state.copy().apply(action.kind(), action.sizeBb());
            return null;
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    private static void checkStrategy(List<String> problems, int[][] strategy, int actionCount) {
        if (strategy.length != HAND_COUNT) {
            problems.add("the strategy has " + strategy.length + " hands instead of " + HAND_COUNT);
            return;
        }
        for (int hand = 0; hand < HAND_COUNT; hand++) {
            int[] values = strategy[hand];
            int handId = hand + 1;
            if (values.length != actionCount) {
                problems.add("hand " + handId + " has " + values.length + " values for " + actionCount + " choices");
                continue;
            }
            int sum = 0;
            for (int value : values) {
                if (value < 0 || value > TOTAL) {
                    problems.add("hand " + handId + " has a value outside 0–1000");
                }
                sum += value;
            }
            if (sum != TOTAL) {
                problems.add("hand " + handId + " sums to " + sum + " instead of " + TOTAL);
            }
        }
    }

    private static void expectAmount(List<String> problems, String name, BigDecimal stored, BigDecimal expected) {
        if (!sameAmount(stored, expected)) {
            problems.add(
                    "the " + name + " is " + SpotPath.format(stored) + " but should be " + SpotPath.format(expected));
        }
    }

    private static boolean sameAmount(BigDecimal a, BigDecimal b) {
        return a != null && b != null && a.compareTo(b) == 0;
    }

    private static StoredAction normalized(StoredAction action) {
        return new StoredAction(
                action.kind(), action.sizeBb() == null ? null : action.sizeBb().stripTrailingZeros());
    }

    private static String describe(StoredAction action) {
        return action.kind().value() + (action.sizeBb() == null ? "" : " " + SpotPath.format(action.sizeBb()));
    }
}
