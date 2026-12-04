import { describe, expect, it } from 'vitest';
import { lineStacks, upcomingPlayers } from './SpotLine';
import { parsePath } from './SpotPath';

const SIX = ['LJ', 'HJ', 'CO', 'BTN', 'SB', 'BB'];

describe('line stacks', () => {
    it('starts with the blinds and the big blind ante taken', () => {
        expect(lineStacks(SIX, 100, 0, []).now).toEqual({ LJ: 100, HJ: 100, CO: 100, BTN: 100, SB: 99.5, BB: 99 });
        expect(lineStacks(SIX, 20, 1, []).now.BB).toBe(18);
    });

    it('follows raises, calls, all-ins and folds', () => {
        const { beforeStep, now, folded } = lineStacks(
            SIX,
            100,
            0,
            parsePath('LJ:R2.5 HJ:F CO:C BTN:R7.5 SB:A BB:F LJ:C'),
        );
        expect(beforeStep).toEqual([100, 100, 100, 100, 99.5, 99, 97.5]);
        expect(now).toMatchObject({ LJ: 0, CO: 97.5, BTN: 92.5, SB: 0, BB: 99 });
        expect([...folded]).toEqual(['HJ', 'BB']);
    });

    it('lists the later players with the spot reached by folding around to them', () => {
        expect(upcomingPlayers(SIX, '', 'LJ')).toEqual([
            { position: 'HJ', path: 'LJ:F' },
            { position: 'CO', path: 'LJ:F HJ:F' },
            { position: 'BTN', path: 'LJ:F HJ:F CO:F' },
            { position: 'SB', path: 'LJ:F HJ:F CO:F BTN:F' },
            // Folding around to the big blind ends the hand.
            { position: 'BB', path: null },
        ]);
        // After an open, folded and all-in players are skipped, and the opener stays in.
        expect(upcomingPlayers(SIX, 'LJ:R2.5 HJ:F CO:A', 'BTN')).toEqual([
            { position: 'SB', path: 'LJ:R2.5 HJ:F CO:A BTN:F' },
            { position: 'BB', path: 'LJ:R2.5 HJ:F CO:A BTN:F SB:F' },
        ]);
    });
});
