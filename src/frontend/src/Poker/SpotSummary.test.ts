import { describe, expect, it } from 'vitest';
import { strategyOf } from '@/Test/Fixtures';
import { GRID_HANDS, handCombos, TOTAL_COMBOS } from './HandGrid';
import { summarize } from './SpotSummary';

describe('spot summary', () => {
    it('counts the combos of each hand', () => {
        expect(handCombos(1)).toBe(6);
        expect(handCombos(14)).toBe(4);
        expect(handCombos(169)).toBe(12);
        expect(GRID_HANDS.reduce((sum, hand) => sum + handCombos(hand.id), 0)).toBe(TOTAL_COMBOS);
        expect(() => handCombos(170)).toThrow(RangeError);
    });

    it('weights each hand by its combos', () => {
        // AA (6 combos) always raises; AKs (4 combos) raises 60 %; everything else folds.
        const shares = summarize(strategyOf(2, { 1: [0, 100], 14: [40, 60] }), 2);
        expect(shares[1]?.combos).toBeCloseTo(8.4);
        expect(shares[1]?.share).toBeCloseTo((8.4 / 1326) * 100);
        expect(shares[0]?.combos).toBeCloseTo(1326 - 8.4);
    });

    it('gives shares that add up to 100 %', () => {
        const strategy = strategyOf(3).map((_, index) => [index % 3 === 0 ? 50 : 0, 30, index % 3 === 0 ? 20 : 70]);
        const total = summarize(strategy, 3).reduce((sum, item) => sum + item.share, 0);
        expect(total).toBeCloseTo(100);
    });
});
