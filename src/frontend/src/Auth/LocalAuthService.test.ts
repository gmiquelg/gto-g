import { describe, expect, it } from 'vitest';
import { MemoryStorage } from '@/Storage/KeyValueStorage';
import { AuthError, type SignUpInput } from './AuthService';
import { LocalAuthService, SESSION_KEY, USERS_KEY } from './LocalAuthService';

const PASSWORD = 'Poker#2026';
const ANA: SignUpInput = { name: ' Ana ', surname: 'Pi', email: 'Ana@Example.com', password: PASSWORD };

function setup() {
    const storage = new MemoryStorage();
    return { storage, auth: new LocalAuthService(storage, globalThis.crypto, 1_000) };
}

async function codeOf(promise: Promise<unknown>): Promise<string> {
    try {
        await promise;
        return 'no error';
    } catch (error) {
        return error instanceof AuthError ? error.code : String(error);
    }
}

describe('LocalAuthService', () => {
    it('signs up without logging in, then keeps the session of a login', async () => {
        const { storage, auth } = setup();
        const user = await auth.signUp(ANA);

        expect(user).toMatchObject({ name: 'Ana', surname: 'Pi', email: 'Ana@Example.com' });
        expect(user.id).toMatch(/^[0-9a-f-]{36}$/);
        expect(Date.parse(user.createdAt)).not.toBeNaN();
        expect(await auth.currentUser()).toBeNull();

        await auth.logIn(ANA.email, PASSWORD);
        expect(await auth.currentUser()).toEqual(user);
        expect(storage.values.get(SESSION_KEY)).toBe(user.id);
    });

    it('stores only a salted hash of the password', async () => {
        const { storage, auth } = setup();
        await auth.signUp(ANA);
        await auth.signUp({ ...ANA, email: 'other@example.com' });

        const stored = storage.values.get(USERS_KEY) ?? '';
        expect(stored).not.toContain(PASSWORD);
        const [first, second] = JSON.parse(stored) as { passwordHash: string; salt: string }[];
        expect(first!.passwordHash).toMatch(/^[0-9a-f]{64}$/);
        expect(first!.salt).not.toBe(second!.salt);
        expect(first!.passwordHash).not.toBe(second!.passwordHash);
    });

    it('rejects a duplicate email in any case and invalid data', async () => {
        const { auth } = setup();
        await auth.signUp(ANA);

        expect(await codeOf(auth.signUp({ ...ANA, email: ' ana@example.COM ' }))).toBe('emailTaken');
        expect(await codeOf(auth.signUp({ ...ANA, email: 'new@example.com', password: 'weakpass' }))).toBe(
            'invalidInput',
        );
        expect(await codeOf(auth.signUp({ ...ANA, email: 'not-an-email' }))).toBe('invalidInput');
        expect(await codeOf(auth.signUp({ ...ANA, email: 'x@example.com', name: '  ' }))).toBe('invalidInput');
    });

    it('logs in with any email case and gives the same error for a wrong email or password', async () => {
        const { auth } = setup();
        const user = await auth.signUp(ANA);
        expect(await auth.currentUser()).toBeNull();

        expect(await codeOf(auth.logIn('ana@example.com', 'Wrong#2026'))).toBe('invalidCredentials');
        expect(await codeOf(auth.logIn('nobody@example.com', PASSWORD))).toBe('invalidCredentials');
        expect(await auth.currentUser()).toBeNull();

        expect(await auth.logIn('ANA@example.com', PASSWORD)).toEqual(user);
        expect(await auth.currentUser()).toEqual(user);
    });

    it('resets a forgotten password', async () => {
        const { auth } = setup();
        await auth.signUp(ANA);
        await auth.logOut();

        await auth.resetPassword('ana@example.com', 'NewPass#1');
        expect(await codeOf(auth.logIn('ana@example.com', PASSWORD))).toBe('invalidCredentials');
        await auth.logIn('ana@example.com', 'NewPass#1');

        expect(await codeOf(auth.resetPassword('nobody@example.com', 'NewPass#1'))).toBe('invalidCredentials');
        expect(await codeOf(auth.resetPassword('ana@example.com', 'weak'))).toBe('invalidInput');
    });

    it('updates the name and surname but never the email', async () => {
        const { auth } = setup();
        await auth.signUp(ANA);
        expect(await codeOf(auth.updateProfile({ name: 'Anna', surname: 'Puig' }))).toBe('notLoggedIn');
        await auth.logIn(ANA.email, PASSWORD);

        const updated = await auth.updateProfile({ name: 'Anna ', surname: 'Puig' });
        expect(updated).toMatchObject({ name: 'Anna', surname: 'Puig', email: 'Ana@Example.com' });
        expect(await auth.currentUser()).toEqual(updated);
        expect(await codeOf(auth.updateProfile({ name: '', surname: 'Puig' }))).toBe('invalidInput');
    });

    it('changes the password only with the current one', async () => {
        const { auth } = setup();
        await auth.signUp(ANA);
        await auth.logIn(ANA.email, PASSWORD);

        expect(await codeOf(auth.changePassword('Wrong#2026', 'NewPass#1'))).toBe('wrongPassword');
        expect(await codeOf(auth.changePassword(PASSWORD, 'weak'))).toBe('invalidInput');
        await auth.changePassword(PASSWORD, 'NewPass#1');

        await auth.logOut();
        expect(await codeOf(auth.changePassword('NewPass#1', 'Other#2026'))).toBe('notLoggedIn');
        await auth.logIn('ana@example.com', 'NewPass#1');
    });

    it('ignores a session of an account that no longer exists and unreadable data', async () => {
        const { storage, auth } = setup();
        await storage.set(SESSION_KEY, 'missing-id');
        expect(await auth.currentUser()).toBeNull();

        await storage.set(USERS_KEY, 'not json');
        expect(await auth.currentUser()).toBeNull();
        await auth.signUp(ANA);
        await auth.logIn(ANA.email, PASSWORD);
        expect(await auth.currentUser()).not.toBeNull();
    });
});
