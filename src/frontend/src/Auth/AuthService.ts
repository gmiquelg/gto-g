export interface User {
    id: string;
    name: string;
    surname: string;
    email: string;
    /** ISO date and time of the signup. */
    createdAt: string;
}

export interface SignUpInput {
    name: string;
    surname: string;
    email: string;
    password: string;
}

/**
 * Why an account operation failed.
 * - `invalidCredentials`: login or reset failed. Deliberately says nothing about which detail was wrong.
 * - `emailTaken`: signup with an email that already has an account.
 * - `wrongPassword`: the current password given to change it is not correct (the user is already logged in).
 * - `invalidInput`: the data breaks a rule (required field, email format, password rule).
 * - `notLoggedIn`: the operation needs a session.
 */
export type AuthErrorCode = 'invalidCredentials' | 'emailTaken' | 'wrongPassword' | 'invalidInput' | 'notLoggedIn';

export class AuthError extends Error {
    readonly code: AuthErrorCode;

    constructor(code: AuthErrorCode) {
        super(code);
        this.name = 'AuthError';
        this.code = code;
    }
}

/**
 * Accounts and the current session. Async so the local implementation can be replaced by a backend one behind the
 * same interface.
 */
export interface AuthService {
    currentUser(): Promise<User | null>;
    /** Creates the account. It does not log in: the user logs in afterwards. */
    signUp(input: SignUpInput): Promise<User>;
    logIn(email: string, password: string): Promise<User>;
    logOut(): Promise<void>;
    /** Local stand-in for the email reset flow: sets a new password for the account of `email`. */
    resetPassword(email: string, newPassword: string): Promise<void>;
    /** Changes the logged-in user's name and surname; the email cannot change. */
    updateProfile(changes: { name: string; surname: string }): Promise<User>;
    changePassword(currentPassword: string, newPassword: string): Promise<void>;
}
