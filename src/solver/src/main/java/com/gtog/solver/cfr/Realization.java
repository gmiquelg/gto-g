package com.gtog.solver.cfr;

import com.gtog.solver.card.HandClass;

/**
 * How much of its raw equity a hand wins when the pot goes to the flop instead of all-in (solver task, section 2.6).
 * Each player's equity is scaled by its factor and the two are renormalised, so the pot is shared out exactly and the
 * two players' shares add up to 1.
 *
 * <ul>
 *   <li><b>Version 1</b> (push/fold formats, {@code V3_1}–{@code V3_6}): position only, in position 1.05, out of
 *       position 0.82, the middle of the published ranges (in position about 1.0–1.1, out of position 0.75–0.9).
 *   <li><b>Version 2</b> (phase 3 onwards): the position factor times the hand's playability, faded towards raw equity
 *       as the stack-to-pot ratio falls (with little behind, the pot is almost all-in). Playability: suited +6 %;
 *       connected +4 %, one gap +2 %, two gaps +1 %, three or more gaps −2 %; both cards ten or better +2 %; kept
 *       between 0.88 and 1.12. The effect is full from a stack-to-pot ratio of 6 down to none at 0.
 *   <li><b>Version 3</b> (phase 5 onwards): version 2 with in position 1.10 and out of position 0.90, and each
 *       player's equity raised to the power 1.2 before the factors (a hand with 30 % equity wins about 26 % of the
 *       pot heads-up, one with 70 % about 74 %), faded with the stack-to-pot ratio like the factors. Version 2 made the
 *       BB defend 80 % against a BTN open; weak hands fold to bets after the flop and realise less than their equity.
 *   <li><b>Version 4</b> (tournaments, after phase 5): version 3 with a knee: below the knee equity counts at a steeper power
 *       ({@link #lowSharpness}), so weak hands realise much less while the hands above it keep version 3's curve.
 *       Version 3 made the BB defend almost every hand in the tournaments, where the big-blind ante makes the call
 *       cheap (about 20 % of the pot): a hand with 30 % equity still kept about a fifth of the pot. Constants below.
 *   <li><b>Version 5</b> (tournaments, after version 4): version 4 with the knee scaled to the number of players in
 *       the pot (× 2 / players: 0.45 heads-up, 0.30 three-way) and a position gap of 0.05. In a three-way pot the average share is a third, so
 *       version 4's knee put almost every hand below it: AA with 64 % three-way equity took about 92 % of the pot. Flat
 *       calls that kept a third player in were worth more than 3-bets, the players behind an early open never
 *       3-bet it in position, and the opens stayed wide.
 *   <li><b>Version 6</b> (cash, after version 5): heads-up flops shared out by a curve fitted on the call values of
 *       a full postflop solver ({@link FittedFlop}), which lets strong hands win more than the pot and dominated
 *       hands lose more than they put in; three-way flops keep version 3.
 *   <li><b>Version 7</b> (cash, after version 6): version 6 refitted with a real rake taken out, plus the preflop
 *       aggressor's initiative ({@link FittedFlop}).
 *   <li><b>Three players</b> (phase 4): the same factors, the middle player in the post-flop order getting the average
 *       of the in-position and out-of-position ones; each share is equity × factor over the sum of the three.
 * </ul>
 *
 * The constants are a model, not measured results: they move the solver's preflop ranges towards what full solvers
 * produce, and a better model replaces them under a new version.
 */
public record Realization(
        int version, double inPosition, double outOfPosition, double sharpness, double knee, double lowSharpness) {

    private static final double FULL_EFFECT_STACK_TO_POT = 6;

    /** Versions 1–3: no knee. */
    public Realization(int version, double inPosition, double outOfPosition, double sharpness) {
        this(version, inPosition, outOfPosition, sharpness, 0, sharpness);
    }

    public static Realization v1() {
        return new Realization(1, 1.05, 0.82, 1);
    }

    public static Realization v2() {
        return new Realization(2, 1.05, 0.82, 1);
    }

    /**
     * Version 3: version 2 with a smaller position gap and equity sharpened by {@link #sharpness} (weak hands realise
     * less than their equity, strong hands more), calibrated in phase 4 (constants below). The system properties
     * {@code gtog.positionGap} and {@code gtog.sharpness} override them for calibration runs only.
     */
    public static Realization v3() {
        return new Realization(3, 1 + V3_POSITION_GAP, 1 - V3_POSITION_GAP, V3_SHARPNESS);
    }

    /**
     * Version 4: version 3 with a knee (constants below), the model of the stored solves. The system properties
     * {@code gtog.positionGap}, {@code gtog.sharpness}, {@code gtog.knee} and {@code gtog.lowSharpness} override them
     * for calibration runs only.
     */
    public static Realization v4() {
        double gap = property("gtog.positionGap", V4_POSITION_GAP);
        return new Realization(
                4,
                1 + gap,
                1 - gap,
                property("gtog.sharpness", V4_SHARPNESS),
                property("gtog.knee", V4_KNEE),
                property("gtog.lowSharpness", V4_LOW_SHARPNESS));
    }

    /**
     * Version 5: version 4 with the knee scaled to the number of players in the pot (constants below). The same
     * system properties as version 4 override them for calibration runs only.
     */
    /** Version 6: {@link FittedFlop} heads-up, version 3's factors and sharpness three-way. */
    public static Realization v6() {
        return new Realization(6, 1 + V3_POSITION_GAP, 1 - V3_POSITION_GAP, V3_SHARPNESS);
    }

    /** Version 7: version 6 refitted with a real rake, and the preflop aggressor's initiative. */
    public static Realization v7() {
        return new Realization(7, 1 + V3_POSITION_GAP, 1 - V3_POSITION_GAP, V3_SHARPNESS);
    }

    private FittedFlop fitted() {
        return version == 7 ? FittedFlop.V7 : FittedFlop.V6;
    }

    /**
     * The share of a heads-up flop pot that the preflop aggressor takes from the caller (versions 7 on; 0 before, and
     * when nobody raised).
     */
    public double initiative(double stackToPot) {
        return version >= 6 ? fitted().initiative(stackToPot) : 0;
    }

    public static Realization v5() {
        double gap = property("gtog.positionGap", V5_POSITION_GAP);
        return new Realization(
                5,
                1 + gap,
                1 - gap,
                property("gtog.sharpness", V5_SHARPNESS),
                property("gtog.knee", V5_KNEE),
                property("gtog.lowSharpness", V5_LOW_SHARPNESS));
    }

    private static double property(String name, double fallback) {
        return Double.parseDouble(System.getProperty(name, String.valueOf(fallback)));
    }

    /**
     * Calibrated on cash 6-max 100 BB against public no-rake charts (solver task, phase 4 record): with a gap of 0.10
     * and a sharpness of 1.2 the BTN opens 40.5 %, the BB defends 70.2 % against it and 47.8 % against the LJ.
     */
    private static final double V3_POSITION_GAP = 0.10;

    private static final double V3_SHARPNESS = 1.2;

    private static final double V4_POSITION_GAP = 0.10;
    private static final double V4_SHARPNESS = 1.2;
    /**
     * Calibrated on tournament 6-max 100 BB against public big-blind-ante charts (solver task, "Realization v4"): with
     * a knee of 0.45 and a low sharpness of 3 the BB defends 57.1 % against the LJ and 74.7 % against the BTN. On cash
     * the same constants made the BB defend 43.9 % against the BTN, so cash keeps version 3.
     */
    private static final double V4_KNEE = 0.45;

    private static final double V4_LOW_SHARPNESS = 3;

    /**
     * Calibrated on tournament 6-max 100 BB against public big-blind-ante charts (solver task, "Realization v5"): with a
     * position gap of 0.05 and version 4's curve, the LJ opens 26.6 %, the BTN 47.2 %, and the BB defends 59.8 % against
     * the LJ and 77.5 % against the BTN. Sharpness, knee and gap tried on version 4 left the opens where they were.
     */
    private static final double V5_POSITION_GAP = 0.05;

    private static final double V5_SHARPNESS = 1.2;
    private static final double V5_KNEE = 0.45;
    private static final double V5_LOW_SHARPNESS = 3;

    /** Versions 1–3 print as before the knee existed, so that their saved solves still match. */
    @Override
    public String toString() {
        String base = "Realization[version=" + version + ", inPosition=" + inPosition + ", outOfPosition="
                + outOfPosition + ", sharpness=" + sharpness;
        return knee == 0 ? base + "]" : base + ", knee=" + knee + ", lowSharpness=" + lowSharpness + "]";
    }

    /**
     * A player's equity before the factors and the renormalisation: raised to the sharpness, and below the knee also
     * to {@code lowSharpness − sharpness} relative to the knee (continuous at the knee), both faded with the
     * stack-to-pot ratio like the factors (raw equity when the pot is all-in). Heads-up.
     */
    public double strength(double equity, double stackToPot) {
        return strength(equity, stackToPot, 2);
    }

    /**
     * {@link #strength(double, double)} in a pot of {@code players}: from version 5 the knee is scaled by 2 /
     * players, so that it sits at the same place relative to an even share of the pot.
     */
    public double strength(double equity, double stackToPot, int players) {
        double knee = kneeFor(players);
        boolean belowKnee = equity < knee;
        if ((sharpness == 1 && !belowKnee) || equity <= 0) {
            return equity;
        }
        double weight = Math.min(1, Math.max(0, stackToPot / FULL_EFFECT_STACK_TO_POT));
        double value = Math.pow(equity, 1 + (sharpness - 1) * weight);
        return belowKnee ? value * Math.pow(equity / knee, (lowSharpness - sharpness) * weight) : value;
    }

    /** The knee in a pot of {@code players}: scaled by 2 / players from version 5, the same for every pot before. */
    public double kneeFor(int players) {
        return version >= 5 ? knee * 2 / players : knee;
    }

    /** Version 1's share: position only. */
    public double share(double equity, boolean inPositionHero) {
        return normalise(
                equity, inPositionHero ? inPosition : outOfPosition, inPositionHero ? outOfPosition : inPosition);
    }

    /** The share of the pot won by {@code hero} against {@code villain} with raw equity {@code equity}. */
    public double share(double equity, HandClass hero, HandClass villain, boolean inPositionHero, double stackToPot) {
        if (version >= 6) {
            return fitted().share(equity, hero, villain, inPositionHero, stackToPot);
        }
        int heroRank = inPositionHero ? 1 : 0;
        double heroPart = strength(equity, stackToPot) * flopFactor(hero, heroRank, 2, stackToPot);
        double villainPart = strength(1 - equity, stackToPot) * flopFactor(villain, 1 - heroRank, 2, stackToPot);
        double total = heroPart + villainPart;
        return total == 0 ? 0.5 : heroPart / total;
    }

    /**
     * What a hand's equity is multiplied by at the flop, before the shares are renormalised: {@code rank} is its place
     * in the post-flop order among the {@code players} in (0 acts first). Version 1: position only, no fade. Version
     * 2: position times playability, faded with the stack-to-pot ratio. With three players the middle one gets the
     * average of the in-position and out-of-position factors.
     */
    public double flopFactor(HandClass hand, int rank, int players, double stackToPot) {
        double position =
                rank == players - 1 ? inPosition : rank == 0 ? outOfPosition : (inPosition + outOfPosition) / 2;
        if (version == 1) {
            return position;
        }
        double weight = Math.min(1, Math.max(0, stackToPot / FULL_EFFECT_STACK_TO_POT));
        return fade(position * playability(hand), weight);
    }

    /**
     * {@link #roundedStackToPot}, but above 6 rounded to 0.5 up to {@link FittedFlop#SPR_HIGH} instead of 6: for the
     * heads-up flops, which version 6 tells apart up there (the other versions see 6 and above alike). Three-way flops
     * keep the coarser rounding: each of their tables takes about 19 MB.
     */
    public static double roundedHeadsUpStackToPot(double stackToPot) {
        if (stackToPot > FULL_EFFECT_STACK_TO_POT) {
            return Math.min(FittedFlop.SPR_HIGH, Math.round(stackToPot * 2) / 2.0);
        }
        return roundedStackToPot(stackToPot);
    }

    /** The fade weight of a stack-to-pot ratio, rounded to 0.05 so that flops share their tables. */
    public static double roundedStackToPot(double stackToPot) {
        double weight = Math.min(1, Math.max(0, stackToPot / FULL_EFFECT_STACK_TO_POT));
        return Math.round(weight * 20) / 20.0 * FULL_EFFECT_STACK_TO_POT;
    }

    static double playability(HandClass hand) {
        double value = 1;
        if (hand.suited()) {
            value += 0.06;
        }
        if (!hand.pair()) {
            int gap = hand.highRank() - hand.lowRank() - 1;
            value += switch (gap) {
                case 0 -> 0.04;
                case 1 -> 0.02;
                case 2 -> 0.01;
                default -> -0.02;
            };
        }
        if (hand.lowRank() >= 8) {
            value += 0.02;
        }
        return Math.min(1.12, Math.max(0.88, value));
    }

    private static double fade(double factor, double weight) {
        return 1 + (factor - 1) * weight;
    }

    private static double normalise(double equity, double heroFactor, double villainFactor) {
        double hero = equity * heroFactor;
        double villain = (1 - equity) * villainFactor;
        double total = hero + villain;
        return total == 0 ? 0.5 : hero / total;
    }
}
