package com.gtog.solver.cfr;

import com.gtog.solver.card.HandClass;
import com.gtog.solver.equity.EquityTable;
import com.gtog.solver.equity.ThreeWayEquity;
import com.gtog.solver.game.GameTree.Pot;
import com.gtog.solver.game.GameTree.Terminal;
import com.gtog.solver.game.Rake;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What each hand of a player wins at a terminal node, in BB relative to its stack before the hand, given how likely
 * every other player is to hold each hand there (their reach).
 *
 * <p>Card removal: an active opponent holds class {@code v} with a probability proportional to the combos of {@code
 * v} that share no card with the hero's hand (two opponents: combo triples). Folded players, the hero included when
 * it folded, count by how often they fold, without card removal. A side pot between two of three players uses their heads-up equity.
 *
 * <p>The {@link Rake} comes out of every pot that reaches the flop (flops and all-in showdowns); a pot won before the
 * flop is not raked.
 */
public final class TerminalValues {

    private static final int N = HandClass.COUNT;
    /** Opponent combos once the hero's two cards are out: C(50, 2). */
    private static final double ONE_OPPONENT = 1225;
    /** Combos of two opponents once the hero's cards are out: C(50, 2) × C(48, 2). */
    private static final double TWO_OPPONENTS = 1225.0 * 1128;

    private final double[] prior = new double[N];
    /** Probability that one opponent holds v, given the hero holds h: [h * N + v]. */
    private final double[] chance = new double[N * N];
    /** {@link #chance} times the hero's equity. */
    private final double[] chanceEquity = new double[N * N];

    private final double[] equity = new double[N * N];

    private final Realization realization;
    private final Rake rake;
    /**
     * Per stack-to-pot ratio (rounded, {@link Realization#roundedStackToPot}), {@link #chance} times the hero's share
     * of a heads-up pot at the flop: [0] with the hero out of position, [1] in position. One table per terminal took
     * about 6 GB on a 9-max tree; the rounded ratios need a few dozen.
     */
    private final Map<Double, double[][]> flopShares = new ConcurrentHashMap<>();
    /** Three-way flop share tables ({@link #threeWayShares}), made when a tree first needs them. */
    private final Map<FlopKey, float[]> flopShares3 = new ConcurrentHashMap<>();
    /** Two opponents: probability of (v1, v2) given h, and the hero's three-way equity, at [(h * N + v1) * N + v2]. */
    private float[] chance3;

    private float[] equity3;

    public TerminalValues(EquityTable table, Realization realization, ThreeWayEquity threeWay) {
        this(table, realization, threeWay, Rake.NONE);
    }

    public TerminalValues(EquityTable table, Realization realization, ThreeWayEquity threeWay, Rake rake) {
        this.realization = realization;
        this.rake = rake;
        for (HandClass hand : HandClass.all()) {
            prior[hand.index()] = hand.comboCount() / (double) HandClass.TOTAL_COMBOS;
        }
        for (int h = 0; h < N; h++) {
            double heroCombos = HandClass.all().get(h).comboCount();
            for (int v = 0; v < N; v++) {
                int index = h * N + v;
                double p = table.comboPairs(h, v) / heroCombos / ONE_OPPONENT;
                double e = table.equity(h, v);
                chance[index] = p;
                equity[index] = e;
                chanceEquity[index] = p * e;
            }
        }
        if (threeWay != null) {
            chance3 = new float[N * N * N];
            equity3 = new float[N * N * N];
            for (int h = 0; h < N; h++) {
                double heroCombos = HandClass.all().get(h).comboCount();
                for (int v1 = 0; v1 < N; v1++) {
                    for (int v2 = 0; v2 < N; v2++) {
                        int index = (h * N + v1) * N + v2;
                        chance3[index] = (float) (threeWay.weight(h, v1, v2) / heroCombos / TWO_OPPONENTS);
                        equity3[index] = (float) threeWay.equity(h, v1, v2);
                    }
                }
            }
        }
    }

    public double[] prior() {
        return prior;
    }

    /** The value of every hand of {@code hero} at {@code terminal}; {@code reach[seat][hand]} for every seat. */
    public double[] values(Terminal terminal, int hero, double[][] reach) {
        int players = reach.length;
        double folded = 1;
        int[] active = terminal.activeSeats();
        for (int seat = 0; seat < players; seat++) {
            if (seat != hero && !terminal.active(seat)) {
                folded *= dot(prior, reach[seat]);
            }
        }
        double[] values = new double[N];
        // What the hero has put in, the BB's ante included (dead money it pays on top of its blind).
        double putIn = terminal.putIn(hero) + (hero == players - 1 ? terminal.ante() : 0);
        if (folded == 0) {
            return values;
        }
        if (!terminal.active(hero)) {
            // A folded hero loses what it put in. Like folded opponents, it is weighted without card removal, so
            // every terminal shares out exactly the chips that were put in.
            double others = folded;
            for (int seat : active) {
                others *= dot(prior, reach[seat]);
            }
            Arrays.fill(values, -putIn * others);
            return values;
        }
        int[] opponents = new int[active.length - 1];
        int count = 0;
        for (int seat : active) {
            if (seat != hero) opponents[count++] = seat;
        }
        switch (terminal.kind()) {
            case FOLDED_TO_WINNER -> Arrays.fill(values, (terminal.pot() - putIn) * folded);
            case FLOP -> {
                if (opponents.length == 2) {
                    flopThreeWay(terminal, hero, opponents, reach, putIn, folded, values);
                    return values;
                }
                if (opponents.length != 1) {
                    throw new IllegalStateException(
                            "Flops with more than three players are not supported: " + terminal);
                }
                double[] opponent = reach[opponents[0]];
                boolean inPosition = terminal.inPositionSeat() == hero;
                double[][] shares = flopShares.computeIfAbsent(
                        Realization.roundedHeadsUpStackToPot(terminal.stackToPot()), this::flopShares);
                double[] share = times(shares[inPosition ? 1 : 0], opponent);
                double[] reachable = times(chance, opponent);
                double pot = rake.kept(terminal.pot());
                // The preflop aggressor's initiative: the same share of the pot in every matchup, from the caller.
                int aggressor = terminal.aggressor();
                double initiative = aggressor == hero
                        ? realization.initiative(terminal.stackToPot())
                        : aggressor == opponents[0] ? -realization.initiative(terminal.stackToPot()) : 0;
                for (int h = 0; h < N; h++) {
                    values[h] = folded * (pot * (share[h] + initiative * reachable[h]) - putIn * reachable[h]);
                }
            }
            case SHOWDOWN -> {
                double kept = keptShare(terminal);
                if (opponents.length == 1) {
                    headsUp(terminal, hero, opponents[0], reach[opponents[0]], putIn, folded, kept, values);
                } else if (opponents.length == 2) {
                    threeWay(terminal, hero, opponents, reach, putIn, folded, kept, values);
                } else {
                    throw new IllegalStateException("Showdowns with more than three players are not supported");
                }
            }
        }
        return values;
    }

    /** The share of the contested pots that the winners keep after the rake (refunds are not raked). */
    private double keptShare(Terminal terminal) {
        double contested = 0;
        for (Pot pot : terminal.pots()) {
            if (pot.seats().length > 1) contested += pot.amount();
        }
        return contested == 0 ? 1 : rake.kept(contested) / contested;
    }

    private void headsUp(
            Terminal terminal,
            int hero,
            int opponent,
            double[] reach,
            double putIn,
            double folded,
            double kept,
            double[] out) {
        double contested = 0;
        double own = 0;
        for (Pot pot : terminal.pots()) {
            if (!contains(pot.seats(), hero)) continue;
            if (pot.seats().length == 1) own += pot.amount();
            else contested += pot.amount() * kept;
        }
        double[] won = times(chanceEquity, reach);
        double[] reachable = times(chance, reach);
        for (int h = 0; h < N; h++) {
            out[h] = folded * (contested * won[h] + (own - putIn) * reachable[h]);
        }
    }

    private void threeWay(
            Terminal terminal,
            int hero,
            int[] opponents,
            double[][] reach,
            double putIn,
            double folded,
            double kept,
            double[] out) {
        if (chance3 == null) {
            throw new IllegalStateException("Three-way showdowns need the three-way equity table");
        }
        int first = opponents[0];
        int second = opponents[1];
        double main = 0;
        double sideFirst = 0;
        double sideSecond = 0;
        double own = 0;
        for (Pot pot : terminal.pots()) {
            int[] seats = pot.seats();
            if (!contains(seats, hero)) continue;
            if (seats.length == 3) main += pot.amount() * kept;
            else if (seats.length == 1) own += pot.amount();
            else if (contains(seats, first)) sideFirst += pot.amount() * kept;
            else sideSecond += pot.amount() * kept;
        }
        double[] r1 = reach[first];
        double[] r2 = reach[second];
        int[] nonZero1 = nonZero(r1);
        int[] nonZero2 = nonZero(r2);
        for (int h = 0; h < N; h++) {
            double total = 0;
            double three = 0;
            double withFirst = 0;
            double withSecond = 0;
            int heroRow = h * N;
            for (int v1 : nonZero1) {
                double p1 = r1[v1];
                int base = (heroRow + v1) * N;
                double rowTotal = 0;
                double rowThree = 0;
                double rowSecond = 0;
                for (int v2 : nonZero2) {
                    double w = chance3[base + v2] * r2[v2];
                    rowTotal += w;
                    rowThree += w * equity3[base + v2];
                    rowSecond += w * equity[heroRow + v2];
                }
                total += p1 * rowTotal;
                three += p1 * rowThree;
                withFirst += p1 * rowTotal * equity[heroRow + v1];
                withSecond += p1 * rowSecond;
            }
            out[h] = folded * (main * three + sideFirst * withFirst + sideSecond * withSecond + (own - putIn) * total);
        }
    }

    /** A three-way pot that goes to the flop: the pot shared by three-way equity and the realization factors. */
    private void flopThreeWay(
            Terminal terminal, int hero, int[] opponents, double[][] reach, double putIn, double folded, double[] out) {
        if (chance3 == null) {
            throw new IllegalStateException("Three-way flops need the three-way equity table");
        }
        int first = opponents[0];
        int second = opponents[1];
        double stackToPot = Realization.roundedStackToPot(terminal.stackToPot());
        FlopKey key = new FlopKey(terminal.postflopRank(hero), terminal.postflopRank(first), stackToPot);
        float[] shares = flopShares3.computeIfAbsent(key, this::threeWayShares);
        double[] r1 = reach[first];
        double[] r2 = reach[second];
        int[] nonZero1 = nonZero(r1);
        int[] nonZero2 = nonZero(r2);
        double pot = rake.kept(terminal.pot());
        for (int h = 0; h < N; h++) {
            double total = 0;
            double won = 0;
            int heroRow = h * N;
            for (int v1 : nonZero1) {
                int base = (heroRow + v1) * N;
                double rowTotal = 0;
                double rowWon = 0;
                for (int v2 : nonZero2) {
                    rowTotal += chance3[base + v2] * r2[v2];
                    rowWon += shares[base + v2] * r2[v2];
                }
                total += r1[v1] * rowTotal;
                won += r1[v1] * rowWon;
            }
            out[h] = folded * (pot * won - putIn * total);
        }
    }

    /** Which three-way share table a flop uses: the hero's and the first opponent's ranks, and the rounded SPR. */
    private record FlopKey(int heroRank, int firstRank, double stackToPot) {}

    /** {@link #chance3} times the hero's share of a three-way pot at the flop, for one seating order and SPR. */
    private float[] threeWayShares(FlopKey key) {
        int secondRank = 3 - key.heroRank() - key.firstRank();
        double[][] factor = new double[3][N];
        for (HandClass hand : HandClass.all()) {
            for (int rank = 0; rank < 3; rank++) {
                factor[rank][hand.index()] = realization.flopFactor(hand, rank, 3, key.stackToPot());
            }
        }
        float[] shares = new float[N * N * N];
        for (int h = 0; h < N; h++) {
            for (int v1 = 0; v1 < N; v1++) {
                for (int v2 = 0; v2 < N; v2++) {
                    int index = (h * N + v1) * N + v2;
                    if (chance3[index] == 0) continue;
                    double spr = key.stackToPot();
                    double hero = realization.strength(equity3[index], spr, 3) * factor[key.heroRank()][h];
                    double one =
                            realization.strength(equity3[(v1 * N + h) * N + v2], spr, 3) * factor[key.firstRank()][v1];
                    double two = realization.strength(equity3[(v2 * N + h) * N + v1], spr, 3) * factor[secondRank][v2];
                    double sum = hero + one + two;
                    shares[index] = (float) (chance3[index] * (sum == 0 ? 1.0 / 3 : hero / sum));
                }
            }
        }
        return shares;
    }

    /** The indexes of the hands a player holds with a reach above 0. */
    private static int[] nonZero(double[] reach) {
        int[] indexes = new int[N];
        int count = 0;
        for (int hand = 0; hand < N; hand++) {
            if (reach[hand] != 0) indexes[count++] = hand;
        }
        return Arrays.copyOf(indexes, count);
    }

    private double[][] flopShares(double stackToPot) {
        double[] outOfPosition = new double[N * N];
        double[] inPosition = new double[N * N];
        for (int h = 0; h < N; h++) {
            HandClass hero = HandClass.all().get(h);
            for (int v = 0; v < N; v++) {
                HandClass villain = HandClass.all().get(v);
                int index = h * N + v;
                outOfPosition[index] =
                        chance[index] * realization.share(equity[index], hero, villain, false, stackToPot);
                inPosition[index] = chance[index] * realization.share(equity[index], hero, villain, true, stackToPot);
            }
        }
        return new double[][] {outOfPosition, inPosition};
    }

    /** {@code matrix · vector} for the N × N matrices: row h is summed over v. */
    private static double[] times(double[] matrix, double[] vector) {
        double[] result = new double[N];
        for (int h = 0; h < N; h++) {
            double sum = 0;
            int row = h * N;
            for (int v = 0; v < N; v++) {
                sum += matrix[row + v] * vector[v];
            }
            result[h] = sum;
        }
        return result;
    }

    static double dot(double[] a, double[] b) {
        double sum = 0;
        for (int index = 0; index < a.length; index++) {
            sum += a[index] * b[index];
        }
        return sum;
    }

    private static boolean contains(int[] seats, int seat) {
        for (int value : seats) {
            if (value == seat) return true;
        }
        return false;
    }
}
