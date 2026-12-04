import type { ReactNode } from 'react';
import type { AuthService, User } from '@/Auth/AuthService';
import { useAuth } from '@/Hooks/useAuth';
import { DEVICE_OWNER, type Preferences, type PreferencesStore } from '@/Storage/PreferencesStore';
import type { DeviceTheme } from '@/Theme/Theme';
import AuthProvider from './AuthProvider';
import PreferencesProvider from './PreferencesProvider';

interface AppProvidersProps {
    authService: AuthService;
    initialUser: User | null;
    preferencesStore: PreferencesStore;
    initialPreferences: Preferences;
    deviceTheme: DeviceTheme;
    children: ReactNode;
}

/** The session, then the preferences of whoever is logged in (the device's when nobody is). */
const AppProviders = ({ authService, initialUser, children, ...preferences }: AppProvidersProps) => (
    <AuthProvider service={authService} initialUser={initialUser}>
        <UserPreferences {...preferences}>{children}</UserPreferences>
    </AuthProvider>
);

const UserPreferences = ({
    preferencesStore,
    initialPreferences,
    deviceTheme,
    children,
}: Omit<AppProvidersProps, 'authService' | 'initialUser'>) => {
    const { user } = useAuth();
    return (
        <PreferencesProvider
            store={preferencesStore}
            owner={user?.id ?? DEVICE_OWNER}
            initial={initialPreferences}
            deviceTheme={deviceTheme}
        >
            {children}
        </PreferencesProvider>
    );
};

export default AppProviders;
