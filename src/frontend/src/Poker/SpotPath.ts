/** Preflop action kinds, in the order a spot lists its choices. */
export const ACTION_KINDS = ['fold', 'check', 'call', 'raise', 'allin'] as const;

export type ActionKind = (typeof ACTION_KINDS)[number];

const LETTERS: Readonly<Record<string, ActionKind>> = { F: 'fold', X: 'check', C: 'call', R: 'raise', A: 'allin' };

/** One action of a path: who acted, what they did and, for a raise, the total raised to. */
export interface PathStep {
    position: string;
    kind: ActionKind;
    raiseTo: number | null;
    /** The path up to and including this step. */
    path: string;
}

/**
 * Splits a spot path ("LJ:F HJ:R2.5", empty for the first spot) into its steps. Throws a `RangeError` for a step
 * that is not `POSITION:F|X|C|R<to>|A`.
 */
export function parsePath(path: string): PathStep[] {
    const tokens = path.trim() === '' ? [] : path.trim().split(/\s+/);
    return tokens.map((token, index) => {
        const match = /^([A-Z0-9+]+):([FXCA]|R(\d+(?:\.\d+)?))$/.exec(token);
        const letter = match?.[2]?.charAt(0);
        const kind = letter === undefined ? undefined : LETTERS[letter];
        if (!match || !match[1] || !kind) throw new RangeError(`Invalid path step: ${token}`);
        return {
            position: match[1],
            kind,
            raiseTo: match[3] === undefined ? null : Number(match[3]),
            path: tokens.slice(0, index + 1).join(' '),
        };
    });
}

/** The path where `positions[index]` acts first, everyone before it having folded. */
export function firstInPath(positions: readonly string[], index: number): string {
    return positions
        .slice(0, index)
        .map((position) => `${position}:F`)
        .join(' ');
}
