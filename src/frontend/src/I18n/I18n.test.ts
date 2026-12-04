import { describe, expect, it } from 'vitest';
import { en } from './en';
import { es } from './es';
import { detectLanguage, isLanguage, isTranslationKey, translate } from './I18n';

function keys(node: object, prefix = ''): string[] {
    return Object.entries(node).flatMap(([key, value]) =>
        typeof value === 'string' ? [prefix + key] : keys(value as object, `${prefix}${key}.`),
    );
}

describe('translate', () => {
    it('returns the text of a key in each language', () => {
        expect(translate('en', 'trainer.start')).toBe('START');
        expect(translate('es', 'trainer.start')).toBe('EMPEZAR');
    });

    it('replaces placeholders and keeps unknown ones', () => {
        expect(translate('en', 'trainer.results.heroCall', { amount: 3, pot: 7.5 })).toBe('You called 3BB. Pot: 7.5BB');
        expect(translate('es', 'trainer.pot', {})).toBe('Bote: {amount}BB');
    });

    it('has the same keys in every language', () => {
        expect(keys(es).sort()).toEqual(keys(en).sort());
    });
});

describe('isTranslationKey', () => {
    it('accepts text keys only', () => {
        expect(isTranslationKey('menu.home')).toBe(true);
        expect(isTranslationKey('menu')).toBe(false);
        expect(isTranslationKey('Home')).toBe(false);
        expect(isTranslationKey('menu.home.extra')).toBe(false);
        expect(isTranslationKey('toString')).toBe(false);
    });
});

describe('detectLanguage', () => {
    it('uses Spanish only when the device prefers it', () => {
        expect(detectLanguage(['es-ES', 'en'])).toBe('es');
        expect(detectLanguage(['es'])).toBe('es');
        expect(detectLanguage(['en-US', 'es'])).toBe('en');
        expect(detectLanguage(['ca-ES'])).toBe('en');
        expect(detectLanguage([])).toBe('en');
    });

    it('validates language values', () => {
        expect(isLanguage('es')).toBe(true);
        expect(isLanguage('fr')).toBe(false);
    });
});
