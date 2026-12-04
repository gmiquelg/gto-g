import { useCallback, useEffect, useMemo, useState, useSyncExternalStore, type ReactNode } from 'react';
import { PreferencesContext, type PreferencesContextValue } from '@/Hooks/usePreferences';
import type { Language } from '@/I18n/I18n';
import { DEVICE_OWNER, type Preferences, type PreferencesStore } from '@/Storage/PreferencesStore';
import { resolveTheme, type DeviceTheme, type ThemePreference } from '@/Theme/Theme';

interface PreferencesProviderProps {
    store: PreferencesStore;
    /** Whose preferences these are: the logged-in user's id, or `DEVICE_OWNER` when nobody is logged in. */
    owner: string;
    /** Preferences loaded before the first render, so the first frame already has the right theme and language. */
    initial: Preferences;
    deviceTheme: DeviceTheme;
    children: ReactNode;
}

/**
 * Holds the theme and language, saves their changes and applies them to the document (`data-theme`, `lang`).
 * Each user has their own preferences. The device's copy always mirrors the last ones used, so the login page and the
 * theme script in `index.html` show them after logout or reload.
 */
const PreferencesProvider = ({ store, owner, initial, deviceTheme, children }: PreferencesProviderProps) => {
    const [preferences, setPreferences] = useState(initial);
    const [loadedOwner, setLoadedOwner] = useState(owner);
    const device = useSyncExternalStore(deviceTheme.subscribe, deviceTheme.current);
    const theme = resolveTheme(preferences.theme, device);

    useEffect(() => {
        document.documentElement.dataset.theme = theme;
    }, [theme]);

    useEffect(() => {
        document.documentElement.lang = preferences.language;
    }, [preferences.language]);

    const save = useCallback(
        (next: Preferences) => {
            const owners = owner === DEVICE_OWNER ? [owner] : [owner, DEVICE_OWNER];
            Promise.all(owners.map((saveOwner) => store.save(saveOwner, next))).catch((error: unknown) =>
                console.error('Failed to save preferences', error),
            );
        },
        [store, owner],
    );

    // Login or logout: switch to the new owner's preferences. A user without saved ones keeps the current ones.
    useEffect(() => {
        if (owner === loadedOwner) return;
        let cancelled = false;
        store
            .load(owner, preferences)
            .then((loaded) => {
                if (cancelled) return;
                setPreferences(loaded);
                setLoadedOwner(owner);
                save(loaded);
            })
            .catch((error: unknown) => console.error('Failed to load preferences', error));
        return () => {
            cancelled = true;
        };
    }, [owner, loadedOwner, preferences, store, save]);

    const update = useCallback(
        (change: Partial<Preferences>) => {
            const next = { ...preferences, ...change };
            setPreferences(next);
            save(next);
        },
        [preferences, save],
    );

    const value = useMemo<PreferencesContextValue>(
        () => ({
            preferences,
            theme,
            setTheme: (themePreference: ThemePreference) => update({ theme: themePreference }),
            setLanguage: (language: Language) => update({ language }),
        }),
        [preferences, theme, update],
    );

    return <PreferencesContext value={value}>{children}</PreferencesContext>;
};

export default PreferencesProvider;
