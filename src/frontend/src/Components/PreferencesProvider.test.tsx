import { act, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { usePreferences, useTranslation } from '@/Hooks/usePreferences';
import { MemoryStorage } from '@/Storage/KeyValueStorage';
import { preferencesKey } from '@/Storage/PreferencesStore';
import { fakeDeviceTheme, renderWithProviders } from '@/Test/Render';

const Probe = () => {
    const { theme, setTheme, setLanguage } = usePreferences();
    const { t } = useTranslation();
    return (
        <div>
            <p>{t('trainer.start')}</p>
            <p>theme: {theme}</p>
            <button onClick={() => setTheme('light')}>light</button>
            <button onClick={() => setTheme('device')}>device</button>
            <button onClick={() => setLanguage('es')}>spanish</button>
        </div>
    );
};

describe('PreferencesProvider', () => {
    it('applies the theme and language to the document', () => {
        renderWithProviders(<Probe />, { preferences: { theme: 'light', language: 'es' } });
        expect(screen.getByText('EMPEZAR')).toBeInTheDocument();
        expect(document.documentElement.dataset.theme).toBe('light');
        expect(document.documentElement.lang).toBe('es');
    });

    it('follows the device theme live when the preference is device', () => {
        const device = fakeDeviceTheme('light');
        renderWithProviders(<Probe />, { preferences: { theme: 'device' }, deviceTheme: device });
        expect(document.documentElement.dataset.theme).toBe('light');

        act(() => device.set('dark'));
        expect(screen.getByText('theme: dark')).toBeInTheDocument();
        expect(document.documentElement.dataset.theme).toBe('dark');
    });

    it('changes and saves the preferences', async () => {
        const user = userEvent.setup();
        const storage = new MemoryStorage();
        renderWithProviders(<Probe />, { storage, deviceTheme: fakeDeviceTheme('dark') });
        expect(document.documentElement.dataset.theme).toBe('dark');

        await user.click(screen.getByRole('button', { name: 'light' }));
        await user.click(screen.getByRole('button', { name: 'spanish' }));

        expect(screen.getByText('EMPEZAR')).toBeInTheDocument();
        expect(document.documentElement.dataset.theme).toBe('light');
        expect(document.documentElement.lang).toBe('es');
        expect(storage.values.get(preferencesKey('device'))).toBe('{"theme":"light","language":"es"}');

        await user.click(screen.getByRole('button', { name: 'device' }));
        expect(document.documentElement.dataset.theme).toBe('dark');
    });

    it('requires the provider', () => {
        vi.spyOn(console, 'error').mockImplementation(() => {});
        const Orphan = () => <p>{useTranslation().t('trainer.start')}</p>;
        expect(() => render(<Orphan />)).toThrow('PreferencesProvider');
    });
});
