import { createDeck, rankIndex, shuffle, type Card, type Rank } from './Cards';
import { defaultRandom, type RandomSource } from './Random';
import type { Action } from './RangeActions';

/** 6-max preflop action order (LJ first, BB last), as the backend names the positions. */
export const POSITION_ACTION_ORDER = ['LJ', 'HJ', 'CO', 'BTN', 'SB', 'BB'] as const;

export const BLINDS_POT = 1.5; // SB 0.5 + BB 1
export const BIG_BLIND = 1;
export const OPEN_RAISE_SIZE = 3; // BB
export const RERAISE_MULTIPLIER = 3;

export type HandTier = 'PREMIUM' | 'STRONG' | 'MEDIUM' | 'WEAK';

export type HandResult = 'hero_fold' | 'hero_call' | 'villain_fold' | 'villain_call';

export interface ActionRecord {
    position: string;
    action: Action;
    size: number;
}

export interface HandState {
    heroPosition: string;
    villainPosition: string;
    heroHand: readonly Card[];
    /** Hidden from the UI; kept for a future evaluation step. */
    villainHand: readonly Card[];
    /** Hidden from the UI; kept for a future evaluation step. */
    villainTier: HandTier;
    pot: number;
    currentBet: number;
    toCall: number;
    actionHistory: readonly ActionRecord[];
    heroToAct: boolean;
    handOver: boolean;
    result: HandResult | null;
}

/** Villain decision; `size` is the total bet in BB (0 for a fold). */
interface VillainDecision {
    action: Action;
    size: number;
}

export function classifyHand(cards: readonly [Card, Card] | readonly Card[]): HandTier {
    const [c1, c2] = cards;
    if (!c1 || !c2) throw new RangeError('A preflop hand has two cards');
    const r1 = rankIndex(c1.value);
    const r2 = rankIndex(c2.value);
    const high = Math.max(r1, r2);
    const low = Math.min(r1, r2);
    const suited = c1.suit === c2.suit;
    const pair = r1 === r2;
    const is = (h: Rank, l: Rank) => high === rankIndex(h) && low === rankIndex(l);
    const isPair = (rank: Rank) => pair && high === rankIndex(rank);

    // PREMIUM: QQ+, AK
    if (isPair('A') || isPair('K') || isPair('Q') || is('A', 'K')) return 'PREMIUM';

    // STRONG: JJ–TT, AQ, AJs, KQs
    if (isPair('J') || isPair('T') || is('A', 'Q')) return 'STRONG';
    if (suited && (is('A', 'J') || is('K', 'Q'))) return 'STRONG';

    // MEDIUM: 99–77, ATs–A9s, KJs, QJs, JTs
    if (pair && high >= rankIndex('7') && high <= rankIndex('9')) return 'MEDIUM';
    if (suited && high === rankIndex('A') && low >= rankIndex('9') && low <= rankIndex('T')) return 'MEDIUM';
    if (suited && (is('K', 'J') || is('Q', 'J') || is('J', 'T'))) return 'MEDIUM';

    return 'WEAK';
}

function weightedChoice<T>(options: readonly { value: T; weight: number }[], random: RandomSource): T {
    const total = options.reduce((sum, option) => sum + option.weight, 0);
    let roll = random() * total;
    for (const option of options) {
        roll -= option.weight;
        if (roll <= 0) return option.value;
    }
    const last = options[options.length - 1];
    if (!last) throw new RangeError('weightedChoice needs at least one option');
    return last.value;
}

/** Villain response when the hero raises to `currentBet`. */
function villainFacingRaise(tier: HandTier, currentBet: number, random: RandomSource): VillainDecision {
    const reraise: VillainDecision = { action: 'raise', size: currentBet * RERAISE_MULTIPLIER };
    const call: VillainDecision = { action: 'call', size: currentBet };
    const fold: VillainDecision = { action: 'fold', size: 0 };
    switch (tier) {
        case 'PREMIUM':
            return weightedChoice(
                [
                    { value: reraise, weight: 60 },
                    { value: call, weight: 40 },
                ],
                random,
            );
        case 'STRONG':
            return weightedChoice(
                [
                    { value: call, weight: 70 },
                    { value: reraise, weight: 30 },
                ],
                random,
            );
        case 'MEDIUM':
            return weightedChoice(
                [
                    { value: fold, weight: 70 },
                    { value: call, weight: 30 },
                ],
                random,
            );
        case 'WEAK':
            return fold;
    }
}

function actionIndex(position: string): number {
    return POSITION_ACTION_ORDER.indexOf(position.toUpperCase() as (typeof POSITION_ACTION_ORDER)[number]);
}

function addToPot(pot: number, amount: number): number {
    return Math.round((pot + amount) * 100) / 100;
}

/**
 * Deals a new preflop hand with the blinds posted. If the villain acts before the hero it always opens to 3 BB.
 * The hero is always next to act.
 */
export function createHand(
    heroPosition: string,
    villainPosition: string,
    random: RandomSource = defaultRandom,
): HandState {
    const deck = shuffle(createDeck(), random);
    const heroHand = deck.slice(0, 2);
    const villainHand = deck.slice(2, 4);
    const villainActsFirst = actionIndex(villainPosition) < actionIndex(heroPosition);

    const state: HandState = {
        heroPosition,
        villainPosition,
        heroHand,
        villainHand,
        villainTier: classifyHand(villainHand),
        pot: BLINDS_POT,
        currentBet: BIG_BLIND,
        toCall: BIG_BLIND,
        actionHistory: [],
        heroToAct: true,
        handOver: false,
        result: null,
    };
    if (!villainActsFirst) return state;

    return {
        ...state,
        pot: addToPot(BLINDS_POT, OPEN_RAISE_SIZE),
        currentBet: OPEN_RAISE_SIZE,
        toCall: OPEN_RAISE_SIZE,
        actionHistory: [{ position: villainPosition, action: 'raise', size: OPEN_RAISE_SIZE }],
    };
}

/** Applies the hero's action and, after a raise, the villain's response. Returns a new state. */
export function applyHeroAction(state: HandState, action: Action, random: RandomSource = defaultRandom): HandState {
    if (!state.heroToAct || state.handOver) return state;

    const hero = state.heroPosition;
    const villain = state.villainPosition;

    if (action === 'fold') {
        return {
            ...state,
            heroToAct: false,
            handOver: true,
            result: 'hero_fold',
            actionHistory: [...state.actionHistory, { position: hero, action: 'fold', size: 0 }],
        };
    }

    if (action === 'call') {
        return {
            ...state,
            pot: addToPot(state.pot, state.toCall),
            heroToAct: false,
            handOver: true,
            result: 'hero_call',
            actionHistory: [...state.actionHistory, { position: hero, action: 'call', size: state.toCall }],
        };
    }

    const raiseSize = state.currentBet * RERAISE_MULTIPLIER;
    const afterRaise: HandState = {
        ...state,
        pot: addToPot(state.pot, raiseSize),
        currentBet: raiseSize,
        heroToAct: false,
        actionHistory: [...state.actionHistory, { position: hero, action: 'raise', size: raiseSize }],
    };

    const response = villainFacingRaise(state.villainTier, raiseSize, random);
    const history = [...afterRaise.actionHistory, { position: villain, ...response }];

    switch (response.action) {
        case 'fold':
            return { ...afterRaise, actionHistory: history, handOver: true, result: 'villain_fold' };
        case 'call':
            return {
                ...afterRaise,
                pot: addToPot(afterRaise.pot, response.size),
                actionHistory: history,
                handOver: true,
                result: 'villain_call',
            };
        case 'raise':
            return {
                ...afterRaise,
                pot: addToPot(afterRaise.pot, response.size),
                currentBet: response.size,
                toCall: response.size,
                actionHistory: history,
                heroToAct: true,
            };
    }
}
