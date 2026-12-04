import { randomIndex, type RandomSource } from './Random';

export const SUITS = ['s', 'h', 'd', 'c'] as const;
export const RANKS = ['2', '3', '4', '5', '6', '7', '8', '9', 'T', 'J', 'Q', 'K', 'A'] as const;

export type Suit = (typeof SUITS)[number];
export type Rank = (typeof RANKS)[number];

export interface Card {
    value: Rank;
    suit: Suit;
}

export function createDeck(): Card[] {
    return SUITS.flatMap((suit) => RANKS.map((value) => ({ value, suit })));
}

/** Fisher–Yates shuffle; returns a new array. */
export function shuffle<T>(items: readonly T[], random: RandomSource): T[] {
    const shuffled = [...items];
    for (let i = shuffled.length - 1; i > 0; i--) {
        const j = randomIndex(i + 1, random);
        [shuffled[i], shuffled[j]] = [shuffled[j] as T, shuffled[i] as T];
    }
    return shuffled;
}

export function rankIndex(rank: Rank): number {
    return RANKS.indexOf(rank);
}
