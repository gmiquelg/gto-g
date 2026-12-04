import { describe, expect, it } from 'vitest';
import { isThemePreference, resolveTheme } from './Theme';

describe('resolveTheme', () => {
    it('uses the device theme only for the device preference', () => {
        expect(resolveTheme('dark', 'light')).toBe('dark');
        expect(resolveTheme('light', 'dark')).toBe('light');
        expect(resolveTheme('device', 'light')).toBe('light');
        expect(resolveTheme('device', 'dark')).toBe('dark');
    });

    it('validates preference values', () => {
        expect(isThemePreference('device')).toBe(true);
        expect(isThemePreference('blue')).toBe(false);
        expect(isThemePreference(undefined)).toBe(false);
    });
});
