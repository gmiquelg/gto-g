export const THEME_PREFERENCES = ['dark', 'light', 'device'] as const;

/** What the user chose; `device` follows the operating system. */
export type ThemePreference = (typeof THEME_PREFERENCES)[number];

/** The theme actually shown. */
export type Theme = 'dark' | 'light';

export const DEFAULT_THEME: ThemePreference = 'dark';

export function isThemePreference(value: unknown): value is ThemePreference {
    return THEME_PREFERENCES.includes(value as ThemePreference);
}

export function resolveTheme(preference: ThemePreference, deviceTheme: Theme): Theme {
    return preference === 'device' ? deviceTheme : preference;
}

/** The operating system's colour scheme, as provided by the platform (`matchMedia` on the web). */
export interface DeviceTheme {
    current(): Theme;
    /** Calls `listener` when the operating system's scheme changes; returns the unsubscribe function. */
    subscribe(listener: () => void): () => void;
}
