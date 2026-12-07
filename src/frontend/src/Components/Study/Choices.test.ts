import { describe, expect, it } from 'vitest';

import type { Translate } from '@/Hooks/usePreferences';
import { translate } from '@/I18n/I18n';

import { choiceLabel } from './Choices';

const english: Translate = (key, values) => translate('en', key, values);
const spanish: Translate = (key, values) => translate('es', key, values);

describe('choiceLabel', () => {
    it('names a call to 1 BB a limp and keeps the size of other calls', () => {
        expect(choiceLabel(english, 'en', 'call', 1)).toBe('Limp');
        expect(choiceLabel(spanish, 'es', 'call', 1)).toBe('Limp');
        expect(choiceLabel(english, 'en', 'call', 2.5)).toBe('Call 2.5');
        expect(choiceLabel(english, 'en', 'call', 9)).toBe('Call 9');
    });

    it('shows the total of raises and all-ins', () => {
        expect(choiceLabel(english, 'en', 'fold', null)).toBe('Fold');
        expect(choiceLabel(english, 'en', 'raise', 7.5)).toBe('Raise 7.5');
        expect(choiceLabel(english, 'en', 'allin', 10)).toBe('All-in 10');
    });
});
