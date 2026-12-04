import { parsePath, type PathStep } from './SpotPath';

const SMALL_BLIND = 0.5;
const BIG_BLIND = 1;

export interface LineStacks {
    /** The stack of each step's player just before that step. */
    beforeStep: number[];
    /** Every position's stack now, after the whole path. */
    now: Readonly<Record<string, number>>;
    /** Positions that folded on the path. */
    folded: ReadonlySet<string>;
    /** Positions that went all-in on the path: they have no more decisions. */
    allIn: ReadonlySet<string>;
}

/**
 * Replays the chips of a path: blinds 0.5 and 1 BB, the ante paid by the big blind, raises to a total, calls up to
 * the current bet and all-ins of the whole stack. `positions` are in action order, ending with SB and BB.
 */
export function lineStacks(
    positions: readonly string[],
    stackBb: number,
    anteBb: number,
    steps: readonly PathStep[],
): LineStacks {
    const bigBlind = positions.at(-1);
    const smallBlind = positions.at(-2);
    const limit = (position: string) => stackBb - (position === bigBlind ? anteBb : 0);
    const putIn = new Map<string, number>(positions.map((position) => [position, 0]));
    if (smallBlind) putIn.set(smallBlind, SMALL_BLIND);
    if (bigBlind) putIn.set(bigBlind, BIG_BLIND);
    let currentBet = BIG_BLIND;
    const folded = new Set<string>();
    const allIn = new Set<string>();
    const left = (position: string) => round(limit(position) - (putIn.get(position) ?? 0));

    const beforeStep = steps.map((step) => {
        const before = left(step.position);
        const total = limit(step.position);
        switch (step.kind) {
            case 'fold':
                folded.add(step.position);
                break;
            case 'call':
                putIn.set(step.position, Math.min(currentBet, total));
                break;
            case 'raise':
                currentBet = step.raiseTo ?? currentBet;
                putIn.set(step.position, currentBet);
                break;
            case 'allin':
                allIn.add(step.position);
                putIn.set(step.position, total);
                currentBet = Math.max(currentBet, total);
                break;
            case 'check':
                break;
        }
        return before;
    });
    return {
        beforeStep,
        now: Object.fromEntries(positions.map((position) => [position, left(position)])),
        folded,
        allIn,
    };
}

function round(value: number): number {
    return Math.round(value * 100) / 100;
}

export interface UpcomingPlayer {
    position: string;
    /** The path where everyone from the player to act up to this one folds; null when that would end the hand. */
    path: string | null;
}

/**
 * The players after `actor` who still have a decision, in table order, each with the spot reached by folding around
 * to them: the default options of a later position.
 */
export function upcomingPlayers(positions: readonly string[], path: string, actor: string): UpcomingPlayer[] {
    const { folded, allIn } = lineStacks(positions, 0, 0, parsePath(path));
    const actorIndex = positions.indexOf(actor);
    if (actorIndex < 0) return [];
    const inHand = (position: string) => !folded.has(position);
    return positions
        .slice(actorIndex + 1)
        .filter((position) => inHand(position) && !allIn.has(position))
        .map((position) => {
            const folding = positions.slice(actorIndex, positions.indexOf(position)).filter(inHand);
            const stillIn = positions.filter((other) => inHand(other) && !folding.includes(other));
            if (stillIn.length < 2) return { position, path: null };
            return { position, path: [path, ...folding.map((other) => `${other}:F`)].filter(Boolean).join(' ') };
        });
}
