import { usePreferences, useTranslation } from '@/Hooks/usePreferences';
import { LANGUAGES, type Language } from '@/I18n/I18n';
import { THEME_PREFERENCES, type ThemePreference } from '@/Theme/Theme';
import SegmentedControl from './Form/SegmentedControl';
import { Icons } from './Icons';

const THEME_ICONS = { dark: Icons.moon, light: Icons.sun, device: Icons.monitor } as const;

/**
 * Theme and language controls. `compact` (pages without an account) shows icons and language codes; the settings
 * page shows the full names.
 */
const PreferenceSwitches = ({ compact = false }: { compact?: boolean }) => {
    const { preferences, setTheme, setLanguage } = usePreferences();
    const { t } = useTranslation();

    const theme = (
        <SegmentedControl<ThemePreference>
            label={t('settings.theme')}
            size={compact ? 'small' : 'normal'}
            value={preferences.theme}
            onChange={setTheme}
            segments={THEME_PREFERENCES.map((value) => ({
                value,
                label: t(`settings.themes.${value}`),
                icon: THEME_ICONS[value],
                iconOnly: compact,
            }))}
        />
    );
    const language = (
        <SegmentedControl<Language>
            label={t('settings.language')}
            size={compact ? 'small' : 'normal'}
            value={preferences.language}
            onChange={setLanguage}
            segments={LANGUAGES.map((value) => ({
                value,
                label: compact ? value.toUpperCase() : t(`settings.languages.${value}`),
            }))}
        />
    );

    if (compact) {
        return (
            <div className="flex items-center gap-3">
                {language}
                {theme}
            </div>
        );
    }
    return (
        <div className="flex flex-col gap-6">
            <div className="flex flex-col gap-2">
                <h3 className="text-sm font-medium text-fg-soft">{t('settings.theme')}</h3>
                {theme}
            </div>
            <div className="flex flex-col gap-2">
                <h3 className="text-sm font-medium text-fg-soft">{t('settings.language')}</h3>
                {language}
            </div>
        </div>
    );
};

export default PreferenceSwitches;
