package com.gtog.solver.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The sizes of section 3 of the solver task, confirmed by Miquel on 2026-12-06. */
class StandardMenuTest {

    /** Replays a path such as {@code "LJ:R2.5 BTN:R7.5"}, folding every seat the path skips. */
    private static TableState at(String code, String path) {
        Format format = Format.byCode(code);
        TableState state = format.start();
        if (path.isEmpty()) {
            return state;
        }
        for (String step : path.split(" ")) {
            String position = step.substring(0, step.indexOf(':'));
            while (!state.position(state.actor()).equals(position)) {
                state = state.after(Action.fold());
            }
            String action = step.substring(step.indexOf(':') + 1);
            state = state.after(
                    switch (action.charAt(0)) {
                        case 'F' -> Action.fold();
                        case 'X' -> Action.check();
                        case 'C' -> Action.call(state.callTotal());
                        case 'A' -> Action.allIn(state.allInTotal());
                        default -> Action.raise(Double.parseDouble(action.substring(1)));
                    });
        }
        return state;
    }

    private static List<Action> menu(String code, String path) {
        return StandardMenu.of(Format.byCode(code)).actions(at(code, path));
    }

    /** Folds until {@code position} is to act. */
    private static List<Action> firstIn(String code, String position) {
        Format format = Format.byCode(code);
        TableState state = format.start();
        while (!state.position(state.actor()).equals(position)) {
            state = state.after(Action.fold());
        }
        return StandardMenu.of(format).actions(state);
    }

    @Test
    void cashOpensAndBlindSizes() {
        String cash = "cash-6max-100bb";
        assertThat(firstIn(cash, "LJ")).containsExactly(Action.fold(), Action.raise(2.5), Action.allIn(100));
        assertThat(firstIn(cash, "SB"))
                .containsExactly(Action.fold(), Action.call(1), Action.raise(3), Action.allIn(100));
        assertThat(menu(cash, "SB:C")).containsExactly(Action.check(), Action.raise(4), Action.allIn(100));
        assertThat(menu(cash, "SB:C BB:R4"))
                .containsExactly(Action.fold(), Action.call(4), Action.raise(12), Action.allIn(100));
        // The BB is in position against the SB's 3-bet: 2.2 × 12 = 26.4, rounded to 26.5.
        assertThat(menu(cash, "SB:C BB:R4 SB:R12"))
                .containsExactly(Action.fold(), Action.call(12), Action.raise(26.5), Action.allIn(100));
        assertThat(menu(cash, "SB:R3"))
                .containsExactly(Action.fold(), Action.call(3), Action.raise(10), Action.allIn(100));
        // The SB is out of position against the BB's 3-bet: 2.5 × 10.
        assertThat(menu(cash, "SB:R3 BB:R10"))
                .containsExactly(Action.fold(), Action.call(10), Action.raise(25), Action.allIn(100));
        assertThat(menu(cash, "SB:R3 BB:R10 SB:R25"))
                .containsExactly(Action.fold(), Action.call(25), Action.allIn(100));
        assertThat(menu(cash, "SB:R3 BB:R10 SB:R25 BB:A")).containsExactly(Action.fold(), Action.call(100));
    }

    @Test
    void cashThreeBetsSqueezesAndFourBets() {
        String cash = "cash-6max-100bb";
        assertThat(menu(cash, "LJ:R2.5 HJ:F CO:F"))
                .containsExactly(Action.fold(), Action.call(2.5), Action.raise(7.5), Action.allIn(100));
        assertThat(menu(cash, "LJ:R2.5 HJ:F CO:F BTN:F SB:F"))
                .containsExactly(Action.fold(), Action.call(2.5), Action.raise(11), Action.allIn(100));
        // Squeeze over an open and one caller: 7.5 + 2.5 in position, 11 + 2.5 from the blinds.
        assertThat(menu(cash, "LJ:R2.5 HJ:C")).contains(Action.raise(10));
        assertThat(menu(cash, "LJ:R2.5 HJ:C CO:F BTN:F SB:F")).contains(Action.raise(13.5));
        // The opener out of position against an in-position 3-bet: 2.5 × 7.5 = 18.75, rounded to 19.
        assertThat(menu(cash, "LJ:R2.5 HJ:F CO:F BTN:R7.5 SB:F BB:F")).contains(Action.raise(19));
        // The opener in position against a blind's 3-bet: 2.2 × 11 = 24.2, rounded to 24.
        assertThat(menu(cash, "LJ:R2.5 HJ:F CO:F BTN:F SB:F BB:R11")).contains(Action.raise(24));
        // Cold 4-bet: 2.3 × 7.5 = 17.25, rounded to 17.5.
        assertThat(menu(cash, "LJ:R2.5 HJ:R7.5")).contains(Action.raise(17.5));
    }

    @Test
    void threePlayersInMeansNoMoreCalls() {
        String cash = "cash-6max-100bb";
        assertThat(menu(cash, "LJ:R2.5 HJ:C CO:C"))
                .containsExactly(Action.fold(), Action.raise(12.5), Action.allIn(100));
        // A 4th player's squeeze starts the count again: two of the three can call it, the third cannot.
        String squeezed = "LJ:R2.5 HJ:C CO:C BTN:R12.5 SB:F BB:F";
        assertThat(menu(cash, squeezed)).contains(Action.call(12.5));
        assertThat(menu(cash, squeezed + " LJ:C")).contains(Action.call(12.5));
        assertThat(menu(cash, squeezed + " LJ:C HJ:C")).doesNotContain(Action.call(12.5));
        // From the 4-bet on, pots are heads-up: once one player has called the 4-bet, the 3-bettor cannot.
        String fourBet = "LJ:R2.5 HJ:C CO:R10 BTN:F SB:F BB:F LJ:R25";
        assertThat(menu(cash, fourBet)).contains(Action.call(25));
        assertThat(menu(cash, fourBet + " HJ:C")).containsExactly(Action.fold(), Action.allIn(100));
    }

    @Test
    void tournamentSizesByDepth() {
        assertThat(firstIn("mtt-6max-100bb", "HJ"))
                .containsExactly(Action.fold(), Action.raise(2.2), Action.allIn(100));
        assertThat(menu("mtt-6max-100bb", "LJ:R2.2 HJ:F CO:F")).contains(Action.raise(6.5));
        assertThat(menu("mtt-6max-50bb", "LJ:R2.2 HJ:F CO:F BTN:F SB:F")).contains(Action.raise(9));

        assertThat(menu("mtt-6max-30bb", "LJ:R2 HJ:F CO:F")).contains(Action.raise(5));
        assertThat(menu("mtt-6max-30bb", "LJ:R2 HJ:F CO:F BTN:F SB:F")).contains(Action.raise(6.5));
        // At 30 BB every 4-bet is all-in, and so is the SB's 3-bet over the isolation raise.
        assertThat(menu("mtt-6max-30bb", "LJ:R2 HJ:F CO:F BTN:R5 SB:F BB:F"))
                .containsExactly(Action.fold(), Action.call(5), Action.allIn(30));
        assertThat(menu("mtt-6max-30bb", "SB:C BB:R3.5"))
                .containsExactly(Action.fold(), Action.call(3.5), Action.allIn(30));

        String short20 = "mtt-6max-20bb";
        assertThat(firstIn(short20, "LJ")).containsExactly(Action.fold(), Action.raise(2), Action.allIn(20));
        assertThat(firstIn(short20, "SB"))
                .containsExactly(Action.fold(), Action.call(1), Action.raise(2.5), Action.allIn(20));
        // The BB's all-in is its stack less the 1 BB ante.
        assertThat(menu(short20, "SB:C")).containsExactly(Action.check(), Action.raise(3.5), Action.allIn(19));
        assertThat(menu(short20, "LJ:R2 HJ:F")).containsExactly(Action.fold(), Action.call(2), Action.allIn(20));
    }

    @Test
    void theColdCallRuleRemovesOnlyTheFlatsOfTheSeatsItExcludes() {
        String code = "mtt-6max-100bb";
        Format format = Format.byCode(code);
        // Every stored solve lets everyone cold-call.
        assertThat(StandardMenu.of(format).coldCalls()).isEqualTo(ColdCalls.EVERYONE);
        StandardMenu buttonAndBlinds = new StandardMenu(SizeProfile.of(format), 3, 2, ColdCalls.BUTTON_AND_BLINDS);
        assertThat(buttonAndBlinds.actions(at(code, "LJ:R2.2")))
                .containsExactly(Action.fold(), Action.raise(6.5), Action.allIn(100));
        assertThat(buttonAndBlinds.actions(at(code, "LJ:R2.2 HJ:F CO:F"))).contains(Action.call(2.2));
        assertThat(buttonAndBlinds.actions(at(code, "LJ:R2.2 HJ:F CO:F BTN:F SB:F")))
                .contains(Action.call(2.2));
        // Facing a 3-bet the rule does not apply, and neither does it to a player who has put chips in by choice.
        assertThat(buttonAndBlinds.actions(at(code, "LJ:R2.2 HJ:F CO:F BTN:R6.5")))
                .contains(Action.call(6.5));
        assertThat(buttonAndBlinds.actions(at(code, "LJ:R2.2 HJ:F CO:F BTN:R6.5 SB:F BB:F")))
                .contains(Action.call(6.5));
    }
}
