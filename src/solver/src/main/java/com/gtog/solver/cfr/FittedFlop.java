package com.gtog.solver.cfr;

import com.gtog.solver.card.HandClass;

/**
 * Realizations 6 and 7: a heads-up flop shared out by a curve fitted on reference call values, instead of a share
 * rule. For each matchup the hero gets {@code pot × g} of the pot, where g depends on the matchup's raw equity e, the
 * stack-to-pot ratio, position and the two hands' shapes, and {@code g(h, v) + g(v, h) = 1}, so the chips are still
 * shared out exactly. Unlike the earlier versions g can go above 1 or below 0: deep, a strong hand wins more than the
 * pot after the flop (AA against KK about 1.2 pots), and a dominated hand loses more than it put in.
 *
 * <p>g − 0.5 = a(L)·x + b(L)·x³ ± p(L) + Σ c_k(L)·(f_k(h) − f_k(v)) + HAND[h] − HAND[v], with x = e − 0.5, L = ln(SPR /
 * 6) for an SPR kept between 3 and 18, p the in-position player's gain, the hand shapes f_k of {@link #shape} and a
 * correction per hand class (fitted in a second step, pulled towards 0). Below an SPR of 3 the curve fades to raw
 * equity at 0. The constants were fitted by least squares on the call values of five 100 BB cash spots of a full
 * postflop solver (BB against a BTN, a UTG and an SB open, CO against a BTN 3-bet, BTN against a BB 3-bet).
 *
 * <ul>
 *   <li><b>Version 6</b> (stored in {@code V3_49}): one offset per pot type, read as rake that both players pay
 *       (16.4 % of the pot up to 1.4 BB). Every observed hero had called preflop, so that offset was what the caller
 *       loses; charging it to both players made every flat call and every small pot too costly: the in-position flats
 *       nearly disappeared and the BTN opened 29 % instead of 41 %.
 *   <li><b>Version 7</b>: the values are fitted with a real rake taken out (5 % up to 0.6 BB, {@code game.Rake}), and
 *       what the caller still loses goes to the preflop aggressor: the initiative, I(L) = {@link #initiative}, about
 *       5 % of a 100 BB single-raised pot and 2–3 % of a 3-bet pot, faded below an SPR of 3 like the curve. Left-out
 *       spots are predicted as well as with version 6 (mean error 0.056 of the pot per hand against 0.060).
 * </ul>
 */
final class FittedFlop {

    static final double SPR_LOW = 3;
    static final double SPR_HIGH = 18;

    /** Version 6's constants. */
    static final FittedFlop V6 = new FittedFlop(
            0.3569,
            0.1657,
            18.6841,
            -1.7289,
            0.0210,
            0.0025,
            0,
            0,
            new double[] {-0.0335, -0.0451, -0.0052, -0.0064, 0.0316, 0.0126, -0.0843, -0.1116},
            new double[] {0.0123, 0.0020, 0.0053, 0.0065, -0.0091, -0.0108, 0.0264, -0.0126},
            new double[] {
                0.1170, 0.1116, 0.0610, 0.0136, -0.0304, -0.0429, -0.0447, -0.0388, -0.0292, -0.0299, -0.0236, -0.0226,
                -0.0290, 0.0579, -0.0131, -0.0319, -0.0542, -0.0424, -0.0395, -0.0343, -0.0312, -0.0269, -0.0221,
                -0.0217, -0.0228, -0.0159, -0.0002, -0.0004, -0.0179, -0.0134, -0.0128, -0.0060, -0.0080, 0.0129,
                0.0116, 0.0129, 0.0097, 0.0112, 0.0073, -0.0013, 0.0031, -0.0006, 0.0027, 0.0112, 0.0114, 0.0048,
                0.0145, 0.0310, 0.0265, 0.0003, 0.0074, 0.0063, 0.0054, 0.0102, 0.0164, 0.0282, 0.0318, 0.0244, -0.0013,
                0.0045, 0.0056, 0.0097, 0.0149, 0.0216, 0.0214, 0.0069, -0.0115, 0.0004, 0.0014, 0.0071, 0.0132, 0.0136,
                0.0034, -0.0125, -0.0011, 0.0008, 0.0073, 0.0012, 0.0030, -0.0131, -0.0007, 0.0010, 0.0012, 0.0042,
                -0.0123, -0.0044, -0.0016, 0.0041, -0.0052, 0.0055, 0.0017, 0.0740, -0.0065, -0.0449, -0.0208, -0.0367,
                -0.0059, -0.0487, -0.0322, -0.0032, 0.0062, -0.0154, -0.0324, 0.0055, 0.0139, 0.0078, -0.0096, -0.0163,
                -0.0202, 0.0086, 0.0111, -0.0080, -0.0053, -0.0235, -0.0070, -0.0108, 0.0095, 0.0004, -0.0152, 0.0012,
                -0.0238, -0.0120, 0.0049, -0.0077, 0.0014, -0.0077, -0.0204, -0.0066, -0.0175, -0.0038, 0.0054, 0.0162,
                -0.0103, -0.0009, -0.0105, -0.0238, 0.0039, -0.0088, 0.0039, 0.0143, 0.0169, 0.0162, -0.0089, 0.0011,
                -0.0079, -0.0242, 0.0082, -0.0035, 0.0106, 0.0223, 0.0255, 0.0170, 0.0175, -0.0047, 0.0056, -0.0071,
                -0.0086, -0.0033, 0.0027, 0.0195, 0.0326, 0.0356, 0.0275, 0.0208, 0.0247, 0.0017, 0.0112, 0.0171, 0.0166
            });

    /** Version 7's constants: version 6's terms refitted with the rake taken out, and the initiative. */
    static final FittedFlop V7 = new FittedFlop(
            0.3700,
            0.1823,
            19.3462,
            -1.5336,
            0.0149,
            0.0070,
            0.0337,
            0.0226,
            new double[] {-0.0346, -0.0466, -0.0053, -0.0065, 0.0327, 0.0130, -0.0871, -0.1156},
            new double[] {0.0123, 0.0012, 0.0055, 0.0067, -0.0090, -0.0112, 0.0261, -0.0152},
            new double[] {
                0.1152, 0.1098, 0.0571, 0.0080, -0.0354, -0.0415, -0.0417, -0.0372, -0.0301, -0.0306, -0.0226, -0.0210,
                -0.0286, 0.0544, -0.0184, -0.0280, -0.0507, -0.0429, -0.0396, -0.0356, -0.0338, -0.0275, -0.0242,
                -0.0241, -0.0245, -0.0181, 0.0029, 0.0025, -0.0172, -0.0085, -0.0085, -0.0039, -0.0047, 0.0151, 0.0109,
                0.0105, 0.0117, 0.0119, 0.0122, -0.0009, 0.0044, -0.0005, 0.0014, 0.0139, 0.0122, -0.0000, 0.0194,
                0.0336, 0.0301, 0.0011, 0.0079, 0.0050, 0.0063, 0.0106, 0.0166, 0.0313, 0.0349, 0.0279, -0.0026, 0.0041,
                0.0052, 0.0095, 0.0149, 0.0245, 0.0248, 0.0082, -0.0125, -0.0002, 0.0008, 0.0068, 0.0161, 0.0166,
                0.0042, -0.0136, -0.0017, 0.0003, 0.0096, 0.0023, 0.0026, -0.0142, -0.0013, 0.0033, 0.0016, 0.0038,
                -0.0134, -0.0028, -0.0015, 0.0037, -0.0060, 0.0051, 0.0012, 0.0701, -0.0097, -0.0475, -0.0223, -0.0439,
                -0.0060, -0.0454, -0.0332, -0.0038, 0.0071, -0.0126, -0.0324, 0.0081, 0.0159, 0.0086, -0.0080, -0.0160,
                -0.0215, 0.0083, 0.0118, -0.0079, -0.0053, -0.0240, -0.0078, -0.0118, 0.0092, -0.0003, -0.0165, 0.0027,
                -0.0253, -0.0130, 0.0045, -0.0087, 0.0008, -0.0087, -0.0218, -0.0077, -0.0187, -0.0045, 0.0051, 0.0162,
                -0.0114, -0.0016, -0.0116, -0.0254, 0.0026, -0.0097, 0.0035, 0.0144, 0.0169, 0.0162, -0.0098, 0.0006,
                -0.0089, -0.0258, 0.0107, -0.0042, 0.0105, 0.0227, 0.0259, 0.0170, 0.0176, -0.0054, 0.0053, -0.0080,
                -0.0097, -0.0061, 0.0023, 0.0198, 0.0334, 0.0364, 0.0280, 0.0211, 0.0251, 0.0013, 0.0110, 0.0171, 0.0167
            });

    /** Whether {@link #hand} is used: the system property {@code gtog.noHandCorrections} turns it off for calibration. */
    private static final boolean HAND_CORRECTIONS = !Boolean.getBoolean("gtog.noHandCorrections");

    private static final double[][] SHAPES = new double[HandClass.COUNT][];

    static {
        for (HandClass hand : HandClass.all()) {
            SHAPES[hand.index()] = shape(hand);
        }
    }

    private final double linear;
    private final double linearBySpr;
    private final double cubic;
    private final double cubicBySpr;
    /** Added to the in-position player's share, taken from the other's: position + positionBySpr × L. */
    private final double position;

    private final double positionBySpr;
    /** Added to the preflop aggressor's share, taken from the caller's: initiative + initiativeBySpr × L. */
    private final double initiative;

    private final double initiativeBySpr;
    /** One weight per hand shape of {@link #shape}, and its change per unit of L. */
    private final double[] shapeWeight;

    private final double[] shapeWeightBySpr;
    /** The correction of each hand class, by hand index (pairs, suited, offsuit, as {@link HandClass#all}). */
    private final double[] hand;

    private FittedFlop(
            double linear,
            double linearBySpr,
            double cubic,
            double cubicBySpr,
            double position,
            double positionBySpr,
            double initiative,
            double initiativeBySpr,
            double[] shapeWeight,
            double[] shapeWeightBySpr,
            double[] hand) {
        this.linear = linear;
        this.linearBySpr = linearBySpr;
        this.cubic = cubic;
        this.cubicBySpr = cubicBySpr;
        this.position = position;
        this.positionBySpr = positionBySpr;
        this.initiative = initiative;
        this.initiativeBySpr = initiativeBySpr;
        this.shapeWeight = shapeWeight;
        this.shapeWeightBySpr = shapeWeightBySpr;
        this.hand = hand;
    }

    private static double level(double stackToPot) {
        return Math.log(Math.min(SPR_HIGH, Math.max(SPR_LOW, stackToPot)) / 6);
    }

    private static double fade(double stackToPot) {
        return Math.min(1, Math.max(0, stackToPot / SPR_LOW));
    }

    /**
     * The share of the pot the preflop aggressor takes from the caller at a heads-up flop, the same for every matchup
     * (so it is added outside the share tables); 0 in version 6.
     */
    double initiative(double stackToPot) {
        return fade(stackToPot) * (initiative + initiativeBySpr * level(stackToPot));
    }

    /** The hero's share of a heads-up pot at the flop, before the initiative: may be above 1 or below 0. */
    double share(double equity, HandClass hero, HandClass villain, boolean inPositionHero, double stackToPot) {
        double fade = fade(stackToPot);
        if (fade == 0) {
            return equity;
        }
        double level = level(stackToPot);
        double x = equity - 0.5;
        double g = 0.5
                + (linear + linearBySpr * level) * x
                + (cubic + cubicBySpr * level) * x * x * x
                + (inPositionHero ? 1 : -1) * (position + positionBySpr * level);
        if (HAND_CORRECTIONS) {
            g += hand[hero.index()] - hand[villain.index()];
        }
        double[] mine = SHAPES[hero.index()];
        double[] theirs = SHAPES[villain.index()];
        for (int k = 0; k < shapeWeight.length; k++) {
            g += (shapeWeight[k] + shapeWeightBySpr[k] * level) * (mine[k] - theirs[k]);
        }
        return equity + fade * (g - equity);
    }

    /**
     * The hand shapes: suited, pair, connected, one gap, three or more gaps, both cards ten or better, offsuit ace,
     * and the top card (ace = 1).
     */
    static double[] shape(HandClass hand) {
        int gap = hand.highRank() - hand.lowRank() - 1;
        boolean pair = hand.pair();
        return new double[] {
            hand.suited() ? 1 : 0,
            pair ? 1 : 0,
            !pair && gap == 0 ? 1 : 0,
            !pair && gap == 1 ? 1 : 0,
            !pair && gap >= 3 ? 1 : 0,
            hand.lowRank() >= 8 ? 1 : 0,
            !pair && !hand.suited() && hand.highRank() == 12 ? 1 : 0,
            hand.highRank() / 12.0
        };
    }
}
