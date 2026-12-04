import { describe, expect, it } from 'vitest';
import { GRID_HANDS, HAND_COUNT, handName } from './HandGrid';

describe('hand grid', () => {
    it('has 169 hands with unique ids 1–169 and unique names', () => {
        expect(GRID_HANDS).toHaveLength(HAND_COUNT);
        expect(GRID_HANDS.map((hand) => hand.id).sort((a, b) => a - b)).toEqual(
            Array.from({ length: HAND_COUNT }, (_, index) => index + 1),
        );
        expect(new Set(GRID_HANDS.map((hand) => hand.name)).size).toBe(HAND_COUNT);
    });

    it.each([
        ['AA', 1],
        ['KK', 2],
        ['22', 13],
        ['AKs', 14],
        ['A2s', 25],
        ['KQs', 26],
        ['32s', 91],
        ['AKo', 92],
        ['AQo', 93],
        ['KQo', 94],
        ['32o', 169],
    ])('%s has id %i (database convention)', (name, id) => {
        expect(GRID_HANDS.find((hand) => hand.name === name)?.id).toBe(id);
    });

    it('names pairs on the diagonal, suited above and offsuit below', () => {
        expect(handName(0, 0)).toBe('AA');
        expect(handName(0, 1)).toBe('AKs');
        expect(handName(1, 0)).toBe('AKo');
        expect(handName(12, 11)).toBe('32o');
    });

    it('lists cells row by row', () => {
        expect(GRID_HANDS.slice(0, 3).map((hand) => hand.name)).toEqual(['AA', 'AKs', 'AQs']);
        expect(GRID_HANDS[13]?.name).toBe('AKo');
    });

    it('rejects cells outside the grid', () => {
        expect(() => handName(13, 0)).toThrow(RangeError);
    });
});
