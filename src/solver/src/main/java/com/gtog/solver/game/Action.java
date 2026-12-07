package com.gtog.solver.game;

/**
 * A choice: its kind and, for call, raise and all-in, the total the player has in after it (BB). Kinds are declared in
 * the order the spots store their choices: fold, check, call, raises by size, all-in.
 */
public record Action(Kind kind, double total) {

    public enum Kind {
        FOLD('F', "fold"),
        CHECK('X', "check"),
        CALL('C', "call"),
        RAISE('R', "raise"),
        ALLIN('A', "allin");

        private final char letter;
        private final String value;

        Kind(char letter, String value) {
            this.letter = letter;
            this.value = value;
        }

        public char letter() {
            return letter;
        }

        /** The value stored in {@code spot_actions.kind}. */
        public String value() {
            return value;
        }
    }

    public static Action fold() {
        return new Action(Kind.FOLD, 0);
    }

    public static Action check() {
        return new Action(Kind.CHECK, 0);
    }

    public static Action call(double total) {
        return new Action(Kind.CALL, total);
    }

    public static Action raise(double total) {
        return new Action(Kind.RAISE, total);
    }

    public static Action allIn(double total) {
        return new Action(Kind.ALLIN, total);
    }

    /** The step letter of a path: {@code F}, {@code X}, {@code C}, {@code R2.5}, {@code A}. */
    public String letter() {
        return kind == Kind.RAISE ? "R" + Amounts.format(total) : String.valueOf(kind.letter);
    }

    /** The stored size: null for fold and check. */
    public Double size() {
        return kind == Kind.FOLD || kind == Kind.CHECK ? null : total;
    }

    @Override
    public String toString() {
        return kind.value + (size() == null ? "" : " " + Amounts.format(total));
    }
}
