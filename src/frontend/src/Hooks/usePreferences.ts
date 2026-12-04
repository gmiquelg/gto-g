import { createContext, useCallback, useContext } from 'react';
import { translate, type Language, type TranslationKey, type TranslationValues } from '@/I18n/I18n';
import type { Preferences } from '@/Storage/PreferencesStore';
import type { Theme, ThemePreference } from '@/Theme/Theme';

export interface PreferencesContextValue {
    preferences: Preferences;
    /** The theme shown, with `device` resolved. */
    theme: Theme;
    setTheme: (theme: ThemePreference) => void;
    setLanguage: (language: Language) => void;
}

export const PreferencesContext = createContext<PreferencesContextValue | null>(null);

/** Theme and language preferences; needs a `PreferencesProvider` above. */
export function usePreferences(): PreferencesContextValue {
    const value = useContext(PreferencesContext);
    if (!value) throw new Error('usePreferences must be used inside a PreferencesProvider');
    return value;
}

export type Translate = (key: TranslationKey, values?: TranslationValues) => string;

/** `t(key, values)` in the current language. */
export function useTranslation(): { t: Translate; language: Language } {
    const { language } = usePreferences().preferences;
    const t = useCallback<Translate>((key, values) => translate(language, key, values), [language]);
    return { t, language };
}
