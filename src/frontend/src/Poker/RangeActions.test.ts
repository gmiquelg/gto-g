import { describe, expect, it } from 'vitest';
import { formTotal, sortByAction, totalFrequency, validateFrequencyForm } from './RangeActions';

describe('range actions', () => {
    it('sorts raise, call, fold', () => {
        const sorted = sortByAction([
            { action: 'fold', frequency: 10 },
            { action: 'raise', frequency: 50 },
            { action: 'call', frequency: 40 },
        ]);
        expect(sorted.map((item) => item.action)).toEqual(['raise', 'call', 'fold']);
    });

    it('sums frequencies', () => {
        expect(totalFrequency([{ frequency: 25 }, { frequency: 75 }])).toBe(100);
        expect(formTotal({ raise: '30', call: '', fold: '20' })).toBe(50);
    });

    it('accepts a form that adds up to 100 and leaves out empty fields', () => {
        expect(validateFrequencyForm({ raise: '60', call: '40', fold: '' })).toEqual({
            ok: true,
            actions: [
                { action: 'raise', frequency: 60 },
                { action: 'call', frequency: 40 },
            ],
        });
    });

    it('rejects an empty form', () => {
        expect(validateFrequencyForm({ raise: '', call: '', fold: '' })).toEqual({
            ok: false,
            error: 'Enter at least one action.',
        });
    });

    it('rejects a total other than 100', () => {
        expect(validateFrequencyForm({ raise: '60', call: '30', fold: '' })).toEqual({
            ok: false,
            error: 'Values must sum to 100. Current: 90',
        });
    });
});
