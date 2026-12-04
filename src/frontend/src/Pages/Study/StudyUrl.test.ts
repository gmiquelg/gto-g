import { describe, expect, it } from 'vitest';
import { readStudySearch, studySearch } from './StudyUrl';

describe('study URL', () => {
    it('writes the path with + between steps', () => {
        expect(studySearch({ format: 'cash-6max-100bb', path: 'LJ:F HJ:R2.5' })).toBe(
            '?format=cash-6max-100bb&path=LJ:F+HJ:R2.5',
        );
        expect(studySearch({ format: 'cash-6max-100bb', path: '' })).toBe('?format=cash-6max-100bb');
        expect(studySearch({ format: null, path: '' })).toBe('');
    });

    it('reads back the same format and path, also with a + in a position name', () => {
        for (const location of [
            { format: 'mtt-9max-20bb', path: 'UTG:F UTG+1:R2 UTG+2:A' },
            { format: 'cash-6max-100bb', path: '' },
            { format: null, path: '' },
        ]) {
            expect(readStudySearch(studySearch(location))).toEqual(location);
        }
    });

    it('reads a path typed with spaces or %20', () => {
        expect(readStudySearch('?format=x&path=LJ:F%20HJ:F').path).toBe('LJ:F HJ:F');
    });
});
