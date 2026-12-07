package com.gtog.solver;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.export.MigrationWriter;
import com.gtog.solver.game.Action;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

/** A spot's strategy in one line: each choice with its share of all hands, weighted by combos. */
final class Summary {

    private Summary() {}

    static String of(MigrationWriter.Spot spot) {
        List<Action> actions = spot.decision().actions();
        int[][] tenths = spot.tenths();
        StringJoiner line = new StringJoiner(", ");
        for (int action = 0; action < actions.size(); action++) {
            double combos = 0;
            for (HandClass hand : HandClass.all()) {
                combos += hand.comboCount() * tenths[hand.index()][action] / 1000.0;
            }
            line.add(String.format(
                    Locale.ROOT, "%s %.1f %%", actions.get(action), combos * 100 / HandClass.TOTAL_COMBOS));
        }
        return line.toString();
    }
}
