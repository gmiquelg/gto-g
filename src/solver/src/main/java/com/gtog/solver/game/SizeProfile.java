package com.gtog.solver.game;

/**
 * The bet sizes of a tree that opens (solver task, section 3, confirmed by Miquel on 2026-12-06). Sizes are totals in
 * BB; ratios multiply the bet being raised. A ratio of 0 means that raise is all-in only.
 *
 * @param open first-in raise from LJ to BTN (and UTG to UTG+2)
 * @param smallBlindRaise first-in raise from the SB
 * @param isolation the BB's raise after an SB limp
 * @param threeBetInPosition 3-bet over an open by a player in position, times the open
 * @param threeBetOutOfPosition 3-bet over an open from the blinds, times the open
 * @param bigBlindVsSmallBlind the BB's 3-bet over the SB's raise, times that raise
 * @param smallBlindVsIsolation the SB's 3-bet over the BB's isolation raise, times that raise
 * @param fourBetInPosition 4-bet by a player in position against the 3-bettor, times the 3-bet
 * @param fourBetOutOfPosition 4-bet by a player out of position against the 3-bettor, times the 3-bet
 * @param coldFourBet 4-bet by a player who had not put chips in, times the 3-bet
 */
public record SizeProfile(
        String name,
        double open,
        double smallBlindRaise,
        double isolation,
        double threeBetInPosition,
        double threeBetOutOfPosition,
        double bigBlindVsSmallBlind,
        double smallBlindVsIsolation,
        double fourBetInPosition,
        double fourBetOutOfPosition,
        double coldFourBet) {

    /** Cash 6-max 100 BB: open 2.5, SB 3, iso 4; 3-bets 7.5 in position, 11 out of position, 10 BB vs SB. */
    public static final SizeProfile CASH_100 =
            new SizeProfile("cash 100 BB", 2.5, 3, 4, 3, 4.4, 10.0 / 3, 3, 2.2, 2.5, 2.3);

    /** Tournaments at 50 and 100 BB: open 2.2, SB 3, iso 4; 3-bets 3 × in position, about 4 × out of position. */
    public static final SizeProfile TOURNAMENT_DEEP =
            new SizeProfile("tournament 50-100 BB", 2.2, 3, 4, 3, 4, 10.0 / 3, 3, 2.2, 2.5, 2.3);

    /** Tournaments at 30 BB: open 2, SB 2.5, iso 3.5; 3-bets 5 and 6.5; every 4-bet and the SB's 3-bet are all-in. */
    public static final SizeProfile TOURNAMENT_30 =
            new SizeProfile("tournament 30 BB", 2, 2.5, 3.5, 2.5, 3.25, 3.25, 0, 0, 0, 0);

    /** Tournaments at 15 and 20 BB: open 2, SB 2.5, iso 3.5; every 3-bet is all-in. */
    public static final SizeProfile TOURNAMENT_SHORT =
            new SizeProfile("tournament 15-20 BB", 2, 2.5, 3.5, 0, 0, 0, 0, 0, 0, 0);

    /** The profile of a format that opens; push/fold formats (below 12 BB) have none. */
    public static SizeProfile of(Format format) {
        if (format.pushFold()) {
            throw new IllegalArgumentException(format.code() + " is a push/fold format");
        }
        if (!format.tournament()) return CASH_100;
        if (format.stackBb() >= 50) return TOURNAMENT_DEEP;
        if (format.stackBb() >= 30) return TOURNAMENT_30;
        return TOURNAMENT_SHORT;
    }

    /** Rounds a 3-bet or 4-bet size worked out from a ratio to 0.5 BB. */
    public static double round(double size) {
        return Math.round(size * 2) / 2.0;
    }
}
