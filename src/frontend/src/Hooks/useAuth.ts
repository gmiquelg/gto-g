import { createContext, useContext } from 'react';
import type { AuthService, User } from '@/Auth/AuthService';

export interface AuthContextValue extends Omit<AuthService, 'currentUser'> {
    /** The logged-in user, or null when nobody is logged in. */
    user: User | null;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

/** The session and the account operations; needs an `AuthProvider` above. */
export function useAuth(): AuthContextValue {
    const value = useContext(AuthContext);
    if (!value) throw new Error('useAuth must be used inside an AuthProvider');
    return value;
}

/** The logged-in user, for screens behind the login guard. */
export function useUser(): User {
    const { user } = useAuth();
    if (!user) throw new Error('useUser needs a logged-in user');
    return user;
}
