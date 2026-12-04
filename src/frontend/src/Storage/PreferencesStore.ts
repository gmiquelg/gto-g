import { isLanguage, type Language } from '@/I18n/I18n';
import { isThemePreference, type ThemePreference } from '@/Theme/Theme';
import type { KeyValueStorage } from './KeyValueStorage';

export interface Preferences {
    theme: ThemePreference;
    language: Language;
}

/** Owner of the preferences until accounts exist: the device. The accounts task switches it to the user's id. */
export const DEVICE_OWNER = 'device';

/** Storage key of an owner's preferences. `index.html` reads the device's one to apply the theme before React starts. */
export function preferencesKey(owner: string): string {
    return `gtog.preferences.${owner}`;
}

/** Reads and writes each owner's preferences; missing or invalid values fall back to `defaults`. */
export class PreferencesStore {
    private readonly storage: KeyValueStorage;

    constructor(storage: KeyValueStorage) {
        this.storage = storage;
    }

    async load(owner: string, defaults: Preferences): Promise<Preferences> {
        const saved = parse(await this.storage.get(preferencesKey(owner)));
        return {
            theme: isThemePreference(saved.theme) ? saved.theme : defaults.theme,
            language: isLanguage(saved.language) ? saved.language : defaults.language,
        };
    }

    save(owner: string, preferences: Preferences): Promise<void> {
        return this.storage.set(preferencesKey(owner), JSON.stringify(preferences));
    }
}

function parse(json: string | null): Record<string, unknown> {
    if (json === null) return {};
    try {
        const value: unknown = JSON.parse(json);
        return typeof value === 'object' && value !== null ? (value as Record<string, unknown>) : {};
    } catch {
        return {};
    }
}
