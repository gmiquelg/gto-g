import { describe, expect, it } from 'vitest';
import { firstInPath, parsePath } from './SpotPath';

describe('spot paths', () => {
    it('splits a path into steps, each with the path up to it', () => {
        expect(parsePath('')).toEqual([]);
        expect(parsePath('LJ:F HJ:R2.5 UTG+1:C BTN:A CO:X')).toEqual([
            { position: 'LJ', kind: 'fold', raiseTo: null, path: 'LJ:F' },
            { position: 'HJ', kind: 'raise', raiseTo: 2.5, path: 'LJ:F HJ:R2.5' },
            { position: 'UTG+1', kind: 'call', raiseTo: null, path: 'LJ:F HJ:R2.5 UTG+1:C' },
            { position: 'BTN', kind: 'allin', raiseTo: null, path: 'LJ:F HJ:R2.5 UTG+1:C BTN:A' },
            { position: 'CO', kind: 'check', raiseTo: null, path: 'LJ:F HJ:R2.5 UTG+1:C BTN:A CO:X' },
        ]);
    });

    it('rejects a malformed step', () => {
        expect(() => parsePath('LJ:R')).toThrow(RangeError);
        expect(() => parsePath('LJ fold')).toThrow('Invalid path step: LJ');
    });

    it('builds the first-in path of a position', () => {
        const positions = ['LJ', 'HJ', 'CO', 'BTN', 'SB', 'BB'];
        expect(firstInPath(positions, 0)).toBe('');
        expect(firstInPath(positions, 3)).toBe('LJ:F HJ:F CO:F');
    });
});
