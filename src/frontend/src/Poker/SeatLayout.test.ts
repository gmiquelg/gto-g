import { describe, expect, it } from 'vitest';
import { HERO_SEAT, positionIndexAtSeat, rotationForHero } from './SeatLayout';

describe('seat layout', () => {
    it.each([0, 1, 2, 3, 4, 5])('puts position %i at the hero seat', (heroIndex) => {
        expect(positionIndexAtSeat(HERO_SEAT, rotationForHero(heroIndex))).toBe(heroIndex);
    });

    it('shows positions in order without rotation', () => {
        expect([0, 1, 2, 3, 4, 5].map((seat) => positionIndexAtSeat(seat, 0))).toEqual([0, 1, 2, 3, 4, 5]);
    });
});
