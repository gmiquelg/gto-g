package com.gtog.spot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PreflopStateTest {

    private static final List<String> SIX_MAX = List.of("LJ", "HJ", "CO", "BTN", "SB", "BB");

    private static PreflopState replay(String path) {
        return replay(path, "100", "0");
    }

    private static PreflopState replay(String path, String stack, String ante) {
        return PreflopState.replay(SIX_MAX, new BigDecimal(stack), new BigDecimal(ante), SpotPath.parse(path));
    }

    @Test
    void startsWithTheBlindsInAndTheFirstPositionToAct() {
        PreflopState state = replay("");

        assertThat(state.actor()).isEqualTo("LJ");
        assertThat(state.pot()).isEqualByComparingTo("1.5");
        assertThat(state.toCall()).isEqualByComparingTo("1");
    }

    @Test
    void followsAnOpenAndAThreeBet() {
        PreflopState state = replay("LJ:R2.5 HJ:F CO:F BTN:R7.5 SB:F BB:F");

        assertThat(state.actor()).isEqualTo("LJ");
        assertThat(state.pot()).isEqualByComparingTo("11.5");
        assertThat(state.toCall()).isEqualByComparingTo("5");
    }

    @Test
    void theBigBlindHasTheOptionAfterALimp() {
        PreflopState state = replay("LJ:F HJ:F CO:F BTN:F SB:C");

        assertThat(state.actor()).isEqualTo("BB");
        assertThat(state.toCall()).isEqualByComparingTo("0");
        assertThat(replay("LJ:F HJ:F CO:F BTN:F SB:C BB:X").actor()).isNull();
    }

    @Test
    void theBettingEndsWhenEveryoneFoldsOrCalls() {
        assertThat(replay("LJ:F HJ:F CO:F BTN:F SB:F").actor()).isNull();
        assertThat(replay("LJ:R2.5 HJ:F CO:F BTN:F SB:F BB:C").actor()).isNull();
    }

    @Test
    void theBigBlindAnteIsDeadMoneyAndComesOutOfItsStack() {
        PreflopState state = replay("LJ:F HJ:F CO:F BTN:F SB:A", "20", "1");

        assertThat(state.actor()).isEqualTo("BB");
        assertThat(state.pot()).isEqualByComparingTo("22");
        assertThat(state.callTotal()).isEqualByComparingTo("19");
        assertThat(state.toCall()).isEqualByComparingTo("18");
    }

    @Test
    void anAllInCallEndsTheBetting() {
        assertThat(replay("LJ:A HJ:F CO:F BTN:F SB:F BB:C").actor()).isNull();
    }

    @Test
    void rejectsIllegalActionsSayingWhy() {
        assertThatThrownBy(() -> replay("HJ:F")).hasMessage("Step 'HJ:F': LJ is to act");
        assertThatThrownBy(() -> replay("LJ:X")).hasMessage("Step 'LJ:X': checking is not allowed when facing a bet");
        assertThatThrownBy(() -> replay("LJ:R1.5")).hasMessage("Step 'LJ:R1.5': a raise must be at least to 2 BB");
        assertThatThrownBy(() -> replay("LJ:R100"))
                .hasMessage("Step 'LJ:R100': a raise to the whole stack is an all-in");
        assertThatThrownBy(() -> replay("LJ:F HJ:F CO:F BTN:F SB:C BB:F"))
                .hasMessage("Step 'BB:F': folding is only allowed when facing a bet");
        assertThatThrownBy(() -> replay("LJ:F HJ:F CO:F BTN:F SB:F BB:X"))
                .hasMessage("Step 'BB:X': the betting is already over");
    }
}
