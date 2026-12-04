import { useMemo, useState, type ReactNode } from 'react';
import type { AuthService, User } from '@/Auth/AuthService';
import { AuthContext, type AuthContextValue } from '@/Hooks/useAuth';

interface AuthProviderProps {
    service: AuthService;
    /** The session loaded before the first render, so a logged-in user never sees the login page flash. */
    initialUser: User | null;
    children: ReactNode;
}

/** Holds the logged-in user and keeps it in step with every account operation. */
const AuthProvider = ({ service, initialUser, children }: AuthProviderProps) => {
    const [user, setUser] = useState(initialUser);

    const value = useMemo<AuthContextValue>(
        () => ({
            user,
            signUp: (input) => service.signUp(input),
            logIn: async (email, password) => {
                const loggedIn = await service.logIn(email, password);
                setUser(loggedIn);
                return loggedIn;
            },
            logOut: async () => {
                await service.logOut();
                setUser(null);
            },
            resetPassword: (email, newPassword) => service.resetPassword(email, newPassword),
            updateProfile: async (changes) => {
                const updated = await service.updateProfile(changes);
                setUser(updated);
                return updated;
            },
            changePassword: (currentPassword, newPassword) => service.changePassword(currentPassword, newPassword),
        }),
        [service, user],
    );

    return <AuthContext value={value}>{children}</AuthContext>;
};

export default AuthProvider;
