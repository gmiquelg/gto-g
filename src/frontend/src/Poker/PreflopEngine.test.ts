import { describe, expect, it } from 'vitest';
import { fixedRandom } from '@/Test/MockApi';
import type { Card, Rank, Suit } from './Cards';
import { applyHeroAction, classifyHand, createHand, type HandState, type HandTier } from './PreflopEngine';

function hand(code: string): Card[] {
    // "AhKs" → [{A,h},{K,s}]
    return [0, 2].map((at) => ({ value: code[at] as Rank, suit: code[at + 1] as Suit }));
}

/** A hand where the hero (CO) is first to act, villain on the BTN with the given tier. */
function heroFirst(villainTier: HandTier): HandState {
    return {
        heroPosition: 'CO',
        villainPosition: 'BTN',
        heroHand: hand('2h7d'),
        villainHand: hand('AhAd'),
        villainTier,
        pot: 1.5,
        currentBet: 1,
        toCall: 1,
        actionHistory: [],
        heroToAct: true,
        handOver: false,
        result: null,
    };
}

describe('classifyHand', () => {
    it.each([
        ['AhAd', 'PREMIUM'],
        ['KsKc', 'PREMIUM'],
        ['QhQd', 'PREMIUM'],
        ['AhKd', 'PREMIUM'],
        ['KhAh', 'PREMIUM'],
        ['JhJd', 'STRONG'],
        ['ThTd', 'STRONG'],
        ['AhQd', 'STRONG'],
        ['AhJh', 'STRONG'],
        ['KsQs', 'STRONG'],
        ['AhJd', 'WEAK'],
        ['KsQd', 'WEAK'],
        ['9h9d', 'MEDIUM'],
        ['7h7d', 'MEDIUM'],
        ['AhTh', 'MEDIUM'],
        ['Ah9h', 'MEDIUM'],
        ['KhJh', 'MEDIUM'],
        ['QhJh', 'MEDIUM'],
        ['JhTh', 'MEDIUM'],
        ['AhTd', 'WEAK'],
        ['Ah8h', 'WEAK'],
        ['6h6d', 'WEAK'],
        ['2h7d', 'WEAK'],
    ] as const)('%s is %s', (cards, tier) => {
        expect(classifyHand(hand(cards))).toBe(tier);
    });
});

describe('createHand', () => {
    it('deals 4 different cards and classifies the villain hand', () => {
        const state = createHand('CO', 'BTN', fixedRandom(0.42, 0.13, 0.77));
        const dealt = [...state.heroHand, ...state.villainHand].map((card) => `${card.value}${card.suit}`);
        expect(new Set(dealt).size).toBe(4);
        expect(state.villainTier).toBe(classifyHand(state.villainHand));
    });

    it('is deterministic for the same random sequence', () => {
        expect(createHand('CO', 'BTN', fixedRandom(0.2, 0.6))).toEqual(createHand('CO', 'BTN', fixedRandom(0.2, 0.6)));
    });

    it('posts the blinds when the hero acts first', () => {
        const state = createHand('CO', 'BTN', fixedRandom(0.5));
        expect(state).toMatchObject({
            pot: 1.5,
            currentBet: 1,
            toCall: 1,
            actionHistory: [],
            heroToAct: true,
            handOver: false,
            result: null,
        });
    });

    it('opens to 3 BB when the villain acts first', () => {
        const state = createHand('bb', 'utg', fixedRandom(0.5));
        expect(state).toMatchObject({
            pot: 4.5,
            currentBet: 3,
            toCall: 3,
            actionHistory: [{ position: 'utg', action: 'raise', size: 3 }],
            heroToAct: true,
        });
    });
});

describe('applyHeroAction', () => {
    it('fold ends the hand', () => {
        const state = applyHeroAction(heroFirst('WEAK'), 'fold');
        expect(state).toMatchObject({ handOver: true, heroToAct: false, result: 'hero_fold', pot: 1.5 });
        expect(state.actionHistory).toEqual([{ position: 'CO', action: 'fold', size: 0 }]);
    });

    it('call adds the amount to call to the pot', () => {
        const opened = { ...heroFirst('WEAK'), pot: 4.5, currentBet: 3, toCall: 3 };
        const state = applyHeroAction(opened, 'call');
        expect(state).toMatchObject({ handOver: true, result: 'hero_call', pot: 7.5 });
        expect(state.actionHistory).toEqual([{ position: 'CO', action: 'call', size: 3 }]);
    });

    it('raise ×3; a WEAK villain always folds', () => {
        const state = applyHeroAction(heroFirst('WEAK'), 'raise', () => {
            throw new Error('WEAK never draws');
        });
        expect(state).toMatchObject({ handOver: true, result: 'villain_fold', pot: 4.5, currentBet: 3 });
        expect(state.actionHistory).toEqual([
            { position: 'CO', action: 'raise', size: 3 },
            { position: 'BTN', action: 'fold', size: 0 },
        ]);
    });

    it.each([
        ['PREMIUM', 0.6, 'raise'],
        ['PREMIUM', 0.61, 'call'],
        ['STRONG', 0.7, 'call'],
        ['STRONG', 0.71, 'raise'],
        ['MEDIUM', 0.7, 'fold'],
        ['MEDIUM', 0.71, 'call'],
    ] as const)('%s villain with roll %f answers %s', (tier, roll, response) => {
        const state = applyHeroAction(heroFirst(tier), 'raise', fixedRandom(roll));
        expect(state.actionHistory.at(-1)?.action).toBe(response);
    });

    it('villain call ends the hand with both bets in the pot', () => {
        const state = applyHeroAction(heroFirst('STRONG'), 'raise', fixedRandom(0.1));
        expect(state).toMatchObject({ handOver: true, result: 'villain_call', pot: 7.5 });
        expect(state.actionHistory.at(-1)).toEqual({ position: 'BTN', action: 'call', size: 3 });
    });

    it('villain 3-bet gives the hero another decision', () => {
        const state = applyHeroAction(heroFirst('PREMIUM'), 'raise', fixedRandom(0.1));
        expect(state).toMatchObject({ handOver: false, heroToAct: true, pot: 13.5, currentBet: 9, toCall: 9 });
        expect(state.actionHistory.at(-1)).toEqual({ position: 'BTN', action: 'raise', size: 9 });

        const called = applyHeroAction(state, 'call');
        expect(called).toMatchObject({ handOver: true, result: 'hero_call', pot: 22.5 });

        const fourBet = applyHeroAction(state, 'raise', fixedRandom(0.9));
        expect(fourBet).toMatchObject({ result: 'villain_call', pot: 67.5, currentBet: 27 });
    });

    it('does not change a finished hand or mutate the input', () => {
        const start = heroFirst('WEAK');
        const finished = applyHeroAction(start, 'fold');
        expect(applyHeroAction(finished, 'raise')).toBe(finished);
        expect(start.actionHistory).toEqual([]);
        expect(start.handOver).toBe(false);
    });
});
