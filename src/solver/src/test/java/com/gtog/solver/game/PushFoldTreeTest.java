package com.gtog.solver.game;

import static org.assertj.core.api.Assertions.assertThat;

import com.gtog.solver.game.GameTree.Decision;
import com.gtog.solver.game.GameTree.Pot;
import com.gtog.solver.game.GameTree.Terminal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class PushFoldTreeTest {

    private static Map<String, Decision> spots(GameTree tree) {
        return tree.decisions().stream().collect(Collectors.toMap(Decision::path, Function.identity()));
    }

    private static Map<String, Terminal> ends(GameTree tree) {
        return tree.terminals().stream().collect(Collectors.toMap(Terminal::path, Function.identity()));
    }

    @Test
    void firstInPlayersShoveOrFoldAndTheSmallBlindCanLimp() {
        GameTree tree = GameTree.build(Format.byCode("mtt-6max-10bb").start(), PushFoldMenu.standard());
        Map<String, Decision> spots = spots(tree);

        Decision root = spots.get("");
        assertThat(root.seat()).isZero();
        assertThat(root.actions()).containsExactly(Action.fold(), Action.allIn(10));
        assertThat(root.pot()).isEqualTo(2.5);

        Decision smallBlind = spots.get("LJ:F HJ:F CO:F BTN:F");
        assertThat(smallBlind.actions()).containsExactly(Action.fold(), Action.call(1), Action.allIn(10));
        assertThat(smallBlind.toCall()).isEqualTo(0.5);

        // After a limp the BB checks or goes all-in for its stack less the ante.
        Decision bigBlind = spots.get("LJ:F HJ:F CO:F BTN:F SB:C");
        assertThat(bigBlind.actions()).containsExactly(Action.check(), Action.allIn(9));
        Decision limper = spots.get("LJ:F HJ:F CO:F BTN:F SB:C BB:A");
        assertThat(limper.actions()).containsExactly(Action.fold(), Action.call(9));

        assertThat(ends(tree).get("LJ:F HJ:F CO:F BTN:F SB:C BB:X").kind()).isEqualTo(Terminal.Kind.FLOP);
    }

    @Test
    void facingAnAllInPlayersCallUntilThreeAreIn() {
        GameTree tree = GameTree.build(Format.byCode("mtt-6max-10bb").start(), PushFoldMenu.standard());
        Map<String, Decision> spots = spots(tree);

        assertThat(spots.get("LJ:A").actions()).containsExactly(Action.fold(), Action.call(10));
        assertThat(spots.get("LJ:A HJ:C").actions()).containsExactly(Action.fold(), Action.call(10));
        // Three players are in: the rest fold without a spot, and the hand goes to showdown.
        assertThat(spots).doesNotContainKey("LJ:A HJ:C CO:C");
        assertThat(ends(tree)).containsKey("LJ:A HJ:C CO:C BTN:F SB:F BB:F");
        // The BB calls all-in for one less (the ante is dead money).
        assertThat(spots.get("LJ:A HJ:F CO:F BTN:F SB:F").actions()).containsExactly(Action.fold(), Action.call(9));
    }

    @Test
    void theAnteMakesASidePotWhenTheBigBlindIsAllIn() {
        GameTree tree = GameTree.build(Format.byCode("mtt-6max-10bb").start(), PushFoldMenu.standard());
        Terminal end = ends(tree).get("LJ:A HJ:C CO:F BTN:F SB:F BB:C");

        List<Pot> pots = end.pots();
        // Main pot: 9 from each of three, the SB's dead 0.5 and the 1 BB ante. Side pot: 1 more from LJ and HJ.
        assertThat(pots).hasSize(2);
        assertThat(pots.get(0).amount()).isEqualTo(28.5);
        assertThat(pots.get(0).seats()).containsExactly(0, 1, 5);
        assertThat(pots.get(1).amount()).isEqualTo(2);
        assertThat(pots.get(1).seats()).containsExactly(0, 1);
        assertThat(end.pot()).isEqualTo(30.5);
    }

    @Test
    void anUncalledShoveIsRefundedAndTheLimpedPotGoesToTheFlopWithTheBigBlindInPosition() {
        GameTree tree = GameTree.build(Format.byCode("mtt-9max-8bb").start(), PushFoldMenu.standard());
        Map<String, Terminal> ends = ends(tree);

        Terminal headsUp = ends.get("UTG:A UTG+1:F UTG+2:F LJ:F HJ:F CO:F BTN:F SB:F BB:C");
        assertThat(headsUp.pots()).extracting(Pot::amount).containsExactly(15.5, 1.0);
        assertThat(headsUp.pots().get(1).seats()).containsExactly(0);

        Terminal limped = ends.get("UTG:F UTG+1:F UTG+2:F LJ:F HJ:F CO:F BTN:F SB:C BB:X");
        assertThat(limped.pot()).isEqualTo(3);
        assertThat(limped.inPositionSeat()).isEqualTo(8);
    }
}
