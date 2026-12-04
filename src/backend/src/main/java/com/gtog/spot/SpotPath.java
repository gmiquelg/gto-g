package com.gtog.spot;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * The actions that lead to a spot, written as {@code POSITION:ACTION} steps separated by single spaces, for example
 * {@code LJ:F HJ:R2.5 CO:C}. Actions: F fold, X check, C call, R&lt;total&gt; raise to a total in BB, A all-in. The first
 * spot of a hand has the empty path.
 */
final class SpotPath {

    /** One step: who acted and what they did. {@code raiseTo} is set for raises only. */
    record Step(String position, ActionKind kind, BigDecimal raiseTo) {

        @Override
        public String toString() {
            return position + ":" + kind.letter() + (raiseTo == null ? "" : format(raiseTo));
        }
    }

    private SpotPath() {}

    /** The steps of {@code path}, or an {@link IllegalArgumentException} saying what is wrong. */
    static List<Step> parse(String path) {
        List<Step> steps = new ArrayList<>();
        if (path.isEmpty()) {
            return steps;
        }
        for (String token : path.split(" ", -1)) {
            steps.add(parseStep(token));
        }
        return steps;
    }

    static String print(List<Step> steps) {
        return String.join(" ", steps.stream().map(Step::toString).toList());
    }

    /** The path of the spot after {@code step}. */
    static String append(String path, Step step) {
        return path.isEmpty() ? step.toString() : path + " " + step;
    }

    /** Sizes without trailing zeros: 2.5, 7.5, 22. */
    static String format(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }

    private static Step parseStep(String token) {
        int colon = token.indexOf(':');
        if (colon <= 0 || colon == token.length() - 1) {
            throw new IllegalArgumentException("Step '" + token + "' is not POSITION:ACTION");
        }
        String position = token.substring(0, colon);
        String action = token.substring(colon + 1);
        ActionKind kind;
        try {
            kind = ActionKind.fromLetter(action.charAt(0));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Step '" + token + "' has an unknown action");
        }
        String size = action.substring(1);
        if (kind != ActionKind.RAISE) {
            if (!size.isEmpty()) {
                throw new IllegalArgumentException("Step '" + token + "' has a size; only raises have one");
            }
            return new Step(position, kind, null);
        }
        try {
            BigDecimal raiseTo = new BigDecimal(size);
            if (raiseTo.signum() <= 0 || !format(raiseTo).equals(size)) {
                throw new NumberFormatException();
            }
            return new Step(position, kind, raiseTo);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Step '" + token + "' needs a size like R2.5");
        }
    }
}
