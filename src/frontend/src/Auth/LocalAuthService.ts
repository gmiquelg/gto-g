import type { KeyValueStorage } from '@/Storage/KeyValueStorage';
import { AuthError, type AuthService, type SignUpInput, type User } from './AuthService';
import { isValidEmail, missingPasswordRules, normalizeEmail } from './Validation';

/** A stored account: the user plus a salted PBKDF2 hash of the password. The password itself is never stored. */
interface StoredUser extends User {
    passwordHash: string;
    salt: string;
}

export const USERS_KEY = 'gtog.users';
export const SESSION_KEY = 'gtog.session';

/** OWASP's 2023 recommendation for PBKDF2-HMAC-SHA256. */
const DEFAULT_ITERATIONS = 600_000;
const SALT_BYTES = 16;
const HASH_BITS = 256;

function toHex(bytes: Uint8Array): string {
    return Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('');
}

function fromHex(hex: string): Uint8Array<ArrayBuffer> {
    return Uint8Array.from(hex.match(/../g) ?? [], (pair) => parseInt(pair, 16));
}

function isStoredUser(value: unknown): value is StoredUser {
    if (typeof value !== 'object' || value === null) return false;
    const user = value as Record<string, unknown>;
    return ['id', 'name', 'surname', 'email', 'createdAt', 'passwordHash', 'salt'].every(
        (field) => typeof user[field] === 'string',
    );
}

function publicUser({ id, name, surname, email, createdAt }: StoredUser): User {
    return { id, name, surname, email, createdAt };
}

function checkPassword(password: string): void {
    if (missingPasswordRules(password).length > 0) throw new AuthError('invalidInput');
}

/**
 * Accounts kept in the browser (for now). Data in localStorage is only as safe as the browser: acceptable for a local
 * prototype, replaced by backend accounts later.
 */
export class LocalAuthService implements AuthService {
    private readonly storage: KeyValueStorage;
    private readonly crypto: Crypto;
    private readonly iterations: number;

    /** `crypto` is the Web Crypto API, passed in so this module stays platform-free (tests use fewer iterations). */
    constructor(storage: KeyValueStorage, crypto: Crypto, iterations = DEFAULT_ITERATIONS) {
        this.storage = storage;
        this.crypto = crypto;
        this.iterations = iterations;
    }

    async currentUser(): Promise<User | null> {
        const user = await this.sessionUser();
        return user ? publicUser(user) : null;
    }

    async signUp(input: SignUpInput): Promise<User> {
        const name = input.name.trim();
        const surname = input.surname.trim();
        const email = input.email.trim();
        if (!name || !surname || !isValidEmail(email)) throw new AuthError('invalidInput');
        checkPassword(input.password);

        const users = await this.users();
        if (users.some((user) => normalizeEmail(user.email) === normalizeEmail(email))) {
            throw new AuthError('emailTaken');
        }
        const user: StoredUser = {
            id: this.crypto.randomUUID(),
            name,
            surname,
            email,
            createdAt: new Date().toISOString(),
            ...(await this.hashNew(input.password)),
        };
        await this.saveUsers([...users, user]);
        return publicUser(user);
    }

    async logIn(email: string, password: string): Promise<User> {
        const user = (await this.users()).find((stored) => normalizeEmail(stored.email) === normalizeEmail(email));
        // Hash even when the email is unknown, so both failures take about the same time.
        const matches = await this.verify(password, user ?? null);
        if (!user || !matches) throw new AuthError('invalidCredentials');
        await this.storage.set(SESSION_KEY, user.id);
        return publicUser(user);
    }

    async logOut(): Promise<void> {
        await this.storage.remove(SESSION_KEY);
    }

    async resetPassword(email: string, newPassword: string): Promise<void> {
        checkPassword(newPassword);
        const users = await this.users();
        const user = users.find((stored) => normalizeEmail(stored.email) === normalizeEmail(email));
        if (!user) throw new AuthError('invalidCredentials');
        await this.replace(users, { ...user, ...(await this.hashNew(newPassword)) });
    }

    async updateProfile(changes: { name: string; surname: string }): Promise<User> {
        const name = changes.name.trim();
        const surname = changes.surname.trim();
        if (!name || !surname) throw new AuthError('invalidInput');
        const user = await this.requireSession();
        const updated = { ...user, name, surname };
        await this.replace(await this.users(), updated);
        return publicUser(updated);
    }

    async changePassword(currentPassword: string, newPassword: string): Promise<void> {
        checkPassword(newPassword);
        const user = await this.requireSession();
        if (!(await this.verify(currentPassword, user))) throw new AuthError('wrongPassword');
        await this.replace(await this.users(), { ...user, ...(await this.hashNew(newPassword)) });
    }

    private async users(): Promise<StoredUser[]> {
        const json = await this.storage.get(USERS_KEY);
        if (!json) return [];
        try {
            const value: unknown = JSON.parse(json);
            return Array.isArray(value) ? value.filter(isStoredUser) : [];
        } catch {
            return [];
        }
    }

    private saveUsers(users: StoredUser[]): Promise<void> {
        return this.storage.set(USERS_KEY, JSON.stringify(users));
    }

    private replace(users: StoredUser[], updated: StoredUser): Promise<void> {
        return this.saveUsers(users.map((user) => (user.id === updated.id ? updated : user)));
    }

    private async sessionUser(): Promise<StoredUser | null> {
        const id = await this.storage.get(SESSION_KEY);
        if (!id) return null;
        return (await this.users()).find((user) => user.id === id) ?? null;
    }

    private async requireSession(): Promise<StoredUser> {
        const user = await this.sessionUser();
        if (!user) throw new AuthError('notLoggedIn');
        return user;
    }

    private async hashNew(password: string): Promise<{ passwordHash: string; salt: string }> {
        const salt = this.crypto.getRandomValues(new Uint8Array(SALT_BYTES));
        return { passwordHash: await this.hash(password, salt), salt: toHex(salt) };
    }

    private async verify(password: string, user: StoredUser | null): Promise<boolean> {
        const salt = user ? fromHex(user.salt) : new Uint8Array(SALT_BYTES);
        const hash = await this.hash(password, salt);
        return user !== null && hash === user.passwordHash;
    }

    private async hash(password: string, salt: Uint8Array<ArrayBuffer>): Promise<string> {
        const key = await this.crypto.subtle.importKey('raw', new TextEncoder().encode(password), 'PBKDF2', false, [
            'deriveBits',
        ]);
        const bits = await this.crypto.subtle.deriveBits(
            { name: 'PBKDF2', hash: 'SHA-256', salt, iterations: this.iterations },
            key,
            HASH_BITS,
        );
        return toHex(new Uint8Array(bits));
    }
}
