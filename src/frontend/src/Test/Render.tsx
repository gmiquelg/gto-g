import { render, type RenderResult } from '@testing-library/react';
import type { ReactElement } from 'react';
import { MemoryRouter } from 'react-router';
import type { AuthService, User } from '@/Auth/AuthService';
import { LocalAuthService } from '@/Auth/LocalAuthService';
import AppProviders from '@/Components/AppProviders';
import { MemoryStorage } from '@/Storage/KeyValueStorage';
import { PreferencesStore, type Preferences } from '@/Storage/PreferencesStore';
import type { DeviceTheme, Theme } from '@/Theme/Theme';

export const TEST_USER: User = {
    id: 'user-1',
    name: 'Miquel',
    surname: 'Gibert',
    email: 'miquel@example.com',
    createdAt: '2026-12-04T10:00:00.000Z',
};

/** A password that meets every rule. */
export const VALID_PASSWORD = 'Poker#2026';

/** Local accounts on `storage`, with few hash iterations so tests stay fast. */
export function testAuthService(storage: MemoryStorage = new MemoryStorage()): LocalAuthService {
    return new LocalAuthService(storage, globalThis.crypto, 1_000);
}

/** A device theme the test controls: `set` changes it and notifies like a real operating system change. */
export function fakeDeviceTheme(initial: Theme = 'dark'): DeviceTheme & { set: (theme: Theme) => void } {
    let current = initial;
    const listeners = new Set<() => void>();
    return {
        current: () => current,
        subscribe: (listener) => {
            listeners.add(listener);
            return () => listeners.delete(listener);
        },
        set: (theme) => {
            current = theme;
            listeners.forEach((listener) => listener());
        },
    };
}

interface RenderOptions {
    preferences?: Partial<Preferences>;
    /** Storage shared by the preferences and the default auth service. */
    storage?: MemoryStorage;
    deviceTheme?: DeviceTheme;
    /** Logged-in user; `null` renders logged out. Defaults to `TEST_USER`. */
    user?: User | null;
    authService?: AuthService;
    /** Initial URL of the router. */
    route?: string;
}

/** Renders `ui` inside a router and the app's providers (English, dark, `TEST_USER` logged in unless given). */
export function renderWithProviders(ui: ReactElement, options: RenderOptions = {}): RenderResult {
    const storage = options.storage ?? new MemoryStorage();
    return render(
        <AppProviders
            authService={options.authService ?? testAuthService(storage)}
            initialUser={options.user === undefined ? TEST_USER : options.user}
            preferencesStore={new PreferencesStore(storage)}
            initialPreferences={{ theme: 'dark', language: 'en', ...options.preferences }}
            deviceTheme={options.deviceTheme ?? fakeDeviceTheme()}
        >
            <MemoryRouter initialEntries={[options.route ?? '/']}>{ui}</MemoryRouter>
        </AppProviders>,
    );
}
