import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import App from './App';
import { LocalAuthService } from './Auth/LocalAuthService';
import AppProviders from './Components/AppProviders';
import { detectLanguage } from './I18n/I18n';
import { WebStorageAdapter } from './Storage/KeyValueStorage';
import { DEVICE_OWNER, PreferencesStore } from './Storage/PreferencesStore';
import { DEFAULT_THEME, type DeviceTheme } from './Theme/Theme';
import './index.css';

/** The operating system's colour scheme, through `matchMedia`. */
function webDeviceTheme(): DeviceTheme {
    const query = window.matchMedia('(prefers-color-scheme: dark)');
    return {
        current: () => (query.matches ? 'dark' : 'light'),
        subscribe: (listener) => {
            query.addEventListener('change', listener);
            return () => query.removeEventListener('change', listener);
        },
    };
}

async function start(): Promise<void> {
    const root = document.getElementById('root');
    if (!root) throw new Error('Missing #root element');

    // The session and the preferences are read before the first render, so nothing flashes.
    const storage = new WebStorageAdapter(window.localStorage);
    const authService = new LocalAuthService(storage, window.crypto);
    const preferencesStore = new PreferencesStore(storage);
    const user = await authService.currentUser();
    const devicePreferences = await preferencesStore.load(DEVICE_OWNER, {
        theme: DEFAULT_THEME,
        language: detectLanguage(navigator.languages),
    });
    const initialPreferences = user ? await preferencesStore.load(user.id, devicePreferences) : devicePreferences;

    createRoot(root).render(
        <StrictMode>
            <AppProviders
                authService={authService}
                initialUser={user}
                preferencesStore={preferencesStore}
                initialPreferences={initialPreferences}
                deviceTheme={webDeviceTheme()}
            >
                <App />
            </AppProviders>
        </StrictMode>,
    );
}

void start();
