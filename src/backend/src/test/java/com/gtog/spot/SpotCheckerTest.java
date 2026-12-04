package com.gtog.spot;

import static com.gtog.spot.ActionKind.ALLIN;
import static com.gtog.spot.ActionKind.CALL;
import static com.gtog.spot.ActionKind.CHECK;
import static com.gtog.spot.ActionKind.FOLD;
import static com.gtog.spot.ActionKind.RAISE;
import static org.assertj.core.api.Assertions.assertThat;

import com.gtog.spot.SpotRepository.Format;
import com.gtog.spot.SpotRepository.StoredAction;
import com.gtog.spot.SpotRepository.StoredSpot;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class SpotCheckerTest {

    static final Format CASH =
            new Format(1, "cash-6max-100bb", "cash", 6, new BigDecimal("100"), BigDecimal.ZERO, "approximate", true);
    static final List<String> SIX_MAX = List.of("LJ", "HJ", "CO", "BTN", "SB", "BB");

    /** A small valid tree: LJ opens, HJ 3-bets, CO goes all-in, BTN can call. */
    static List<StoredSpot> smallTree() {
        return new ArrayList<>(List.of(
                spot("", "LJ", "1.5", "1", action(FOLD, null), action(RAISE, "2.5"), action(ALLIN, "100")),
                spot("LJ:R2.5", "HJ", "4", "2.5", action(FOLD, null), action(CALL, "2.5"), action(RAISE, "7.5")),
                spot("LJ:R2.5 HJ:R7.5", "CO", "11.5", "7.5", action(FOLD, null), action(ALLIN, "100")),
                spot("LJ:R2.5 HJ:R7.5 CO:A", "BTN", "111.5", "100", action(FOLD, null), action(CALL, "100"))));
    }

    static StoredAction action(ActionKind kind, String size) {
        return new StoredAction(kind, size == null ? null : new BigDecimal(size));
    }

    /** A spot whose hands all take the first choice. */
    static StoredSpot spot(String path, String actor, String pot, String toCall, StoredAction... actions) {
        int[][] strategy = new int[SpotChecker.HAND_COUNT][actions.length];
        for (int[] hand : strategy) {
            hand[0] = SpotChecker.TOTAL;
        }
        return new StoredSpot(
                0, path, actor, new BigDecimal(pot), new BigDecimal(toCall), null, List.of(actions), strategy);
    }

    private static List<String> problemsWith(StoredSpot replacement) {
        List<StoredSpot> spots = smallTree();
        spots.replaceAll(spot -> spot.path().equals(replacement.path()) ? replacement : spot);
        if (spots.stream().noneMatch(spot -> spot.path().equals(replacement.path()))) {
            spots.add(replacement);
        }
        return SpotChecker.check(CASH, SIX_MAX, spots);
    }

    @Test
    void acceptsAValidTree() {
        assertThat(SpotChecker.check(CASH, SIX_MAX, smallTree())).isEmpty();
    }

    @Test
    void rejectsAnIllegalPath() {
        assertThat(problemsWith(spot("HJ:F", "CO", "1.5", "1", action(FOLD, null))))
                .containsExactly("cash-6max-100bb 'HJ:F': Step 'HJ:F': LJ is to act");
        assertThat(problemsWith(spot("LJ:F HJ:F CO:F BTN:F SB:F", "BB", "1.5", "0", action(CHECK, null))))
                .containsExactly("cash-6max-100bb 'LJ:F HJ:F CO:F BTN:F SB:F': the betting is over after this path,"
                        + " so there is no spot");
    }

    @Test
    void rejectsAWrongActorPotOrAmountToCall() {
        assertThat(problemsWith(
                        spot("", "HJ", "2", "1.5", action(FOLD, null), action(RAISE, "2.5"), action(ALLIN, "100"))))
                .containsExactly(
                        "cash-6max-100bb '': the actor is HJ but LJ is to act",
                        "cash-6max-100bb '': the pot is 2 but should be 1.5",
                        "cash-6max-100bb '': the to call is 1.5 but should be 1");
    }

    @Test
    void rejectsASpotWhoseParentIsMissingOrDoesNotLeadToIt() {
        assertThat(problemsWith(spot("LJ:R3 HJ:F", "CO", "4.5", "3", action(FOLD, null))))
                .contains("cash-6max-100bb 'LJ:R3 HJ:F': the spot before it is missing");
        assertThat(problemsWith(spot("LJ:R3", "HJ", "4.5", "3", action(FOLD, null))))
                .containsExactly("cash-6max-100bb 'LJ:R3': the spot before it has no choice 'LJ:R3'");
    }

    @Test
    void rejectsIllegalRepeatedOrUnorderedChoices() {
        assertThat(problemsWith(spot("LJ:R2.5", "HJ", "4", "2.5", action(CHECK, null), action(CALL, "2"))))
                .containsExactly(
                        "cash-6max-100bb 'LJ:R2.5': the choice check: checking is not allowed when facing a bet",
                        "cash-6max-100bb 'LJ:R2.5': the choice call 2: its size should be 2.5",
                        "cash-6max-100bb 'LJ:R2.5 HJ:R7.5': the spot before it has no choice 'HJ:R7.5'");
        assertThat(problemsWith(spot(
                        "LJ:R2.5", "HJ", "4", "2.5", action(RAISE, "7.5"), action(FOLD, null), action(RAISE, "7.50"))))
                .contains(
                        "cash-6max-100bb 'LJ:R2.5': the choice raise 7.5 is repeated",
                        "cash-6max-100bb 'LJ:R2.5': the choices are not in order (fold, check, call, raises by size,"
                                + " all-in)");
    }

    @Test
    void rejectsAStrategyWithMissingHandsOrBadSums() {
        StoredSpot root = smallTree().getFirst();
        int[][] short168 = Arrays.copyOf(root.strategy(), 168);
        assertThat(problemsWith(withStrategy(root, short168)))
                .containsExactly("cash-6max-100bb '': the strategy has 168 hands instead of 169");

        int[][] bad = Arrays.stream(root.strategy()).map(int[]::clone).toArray(int[][]::new);
        bad[0] = new int[] {999, 0, 0};
        bad[1] = new int[] {1000, 0};
        bad[2] = new int[] {1001, -1, 0};
        assertThat(problemsWith(withStrategy(root, bad)))
                .containsExactly(
                        "cash-6max-100bb '': hand 1 sums to 999 instead of 1000",
                        "cash-6max-100bb '': hand 2 has 2 values for 3 choices",
                        "cash-6max-100bb '': hand 3 has a value outside 0–1000",
                        "cash-6max-100bb '': hand 3 has a value outside 0–1000");
    }

    private static StoredSpot withStrategy(StoredSpot spot, int[][] strategy) {
        return new StoredSpot(
                spot.id(),
                spot.path(),
                spot.actor(),
                spot.potBb(),
                spot.toCallBb(),
                spot.reach(),
                spot.actions(),
                strategy);
    }
}
