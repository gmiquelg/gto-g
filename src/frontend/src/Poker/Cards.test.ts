import { describe, expect, it } from 'vitest';
import { fixedRandom } from '@/Test/MockApi';
import { createDeck, shuffle } from './Cards';

describe('createDeck', () => {
    it('has 52 unique cards', () => {
        const deck = createDeck();
        expect(deck).toHaveLength(52);
        expect(new Set(deck.map((card) => `${card.value}${card.suit}`)).size).toBe(52);
    });
});

describe('shuffle', () => {
    it('returns a permutation and leaves the input untouched', () => {
        const deck = createDeck();
        const shuffled = shuffle(deck, Math.random);
        expect(shuffled).not.toBe(deck);
        expect(deck).toEqual(createDeck());
        expect([...shuffled].sort(byCard)).toEqual([...deck].sort(byCard));
    });

    it('is deterministic for the same random sequence', () => {
        expect(shuffle(createDeck(), fixedRandom(0.3, 0.9, 0.1))).toEqual(
            shuffle(createDeck(), fixedRandom(0.3, 0.9, 0.1)),
        );
    });

    it('swaps from the end like Fisher–Yates', () => {
        // random() = 0 always picks index 0: [a,b,c] → i=2 swap(2,0) → [c,b,a] → i=1 swap(1,0) → [b,c,a]
        expect(shuffle(['a', 'b', 'c'], () => 0)).toEqual(['b', 'c', 'a']);
    });
});

function byCard(a: { value: string; suit: string }, b: { value: string; suit: string }) {
    return `${a.value}${a.suit}`.localeCompare(`${b.value}${b.suit}`);
}
