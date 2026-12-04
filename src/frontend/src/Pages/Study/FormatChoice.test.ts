import { describe, expect, it } from 'vitest';
import type { Format } from '@/Api/FormatsApi';
import { FORMATS } from '@/Test/Fixtures';
import { defaultFormat, gameTypes, stackFormats, switchFormat, tableSizes } from './FormatChoice';

const byCode = (code: string): Format => FORMATS.find((format) => format.code === code)!;

describe('format choice', () => {
    it('lists the games, tables and stacks that exist', () => {
        expect(gameTypes(FORMATS)).toEqual(['cash', 'tournament']);
        expect(tableSizes(FORMATS, 'cash')).toEqual([6]);
        expect(tableSizes(FORMATS, 'tournament')).toEqual([6, 9]);
        expect(stackFormats(FORMATS, 'tournament', 9).map((format) => format.stackBb)).toEqual([100, 20]);
    });

    it('defaults to the first format with data', () => {
        expect(defaultFormat(FORMATS)?.code).toBe('cash-6max-100bb');
        expect(defaultFormat(FORMATS.slice(1))?.code).toBe('mtt-6max-100bb');
    });

    it('keeps the table and stack when they exist in the new game or table', () => {
        expect(switchFormat(FORMATS, byCode('cash-6max-100bb'), { gameType: 'tournament' }).code).toBe(
            'mtt-6max-100bb',
        );
        expect(switchFormat(FORMATS, byCode('mtt-6max-20bb'), { tableSize: 9 }).code).toBe('mtt-9max-20bb');
        // Cash has no 9-max: the table falls back to 6-max.
        expect(switchFormat(FORMATS, byCode('mtt-9max-20bb'), { gameType: 'cash' }).code).toBe('cash-6max-100bb');
    });
});
