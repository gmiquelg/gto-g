import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it } from 'vitest';
import { MemoryStorage } from '@/Storage/KeyValueStorage';
import { preferencesKey } from '@/Storage/PreferencesStore';
import { MENU, POSITIONS } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import { renderWithProviders, testAuthService, VALID_PASSWORD } from '@/Test/Render';
import { AppRoutes } from './App';

const ANA = { name: 'Ana', surname: 'Pi', email: 'ana@example.com', password: VALID_PASSWORD };

beforeEach(() => {
    mockApi({ '/api/menus/MMAIN': MENU, '/api/positions': POSITIONS });
});

/** A storage with Ana's account, logged out. */
async function withAccount() {
    const storage = new MemoryStorage();
    const auth = testAuthService(storage);
    await auth.signUp(ANA);
    await auth.logOut();
    return { storage, auth };
}

describe('access', () => {
    it('sends a visitor to the login page and back to the requested page after logging in', async () => {
        const user = userEvent.setup();
        const { storage, auth } = await withAccount();
        renderWithProviders(<AppRoutes />, { storage, authService: auth, user: null, route: '/trainer' });

        // Pages load on demand, so the first query of a page waits for it.
        expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument();
        expect(screen.queryByRole('navigation')).not.toBeInTheDocument();

        await user.type(screen.getByLabelText('Email'), 'ANA@example.com');
        await user.type(screen.getByLabelText('Password'), VALID_PASSWORD);
        await user.click(screen.getByRole('button', { name: 'Log in' }));

        expect(await screen.findByRole('button', { name: 'START' })).toBeInTheDocument();
        expect(document.title).toBe('Trainer | GTO-G');
    });

    it('shows one generic message for any login failure', async () => {
        const user = userEvent.setup();
        const { storage, auth } = await withAccount();
        renderWithProviders(<AppRoutes />, { storage, authService: auth, user: null, route: '/login' });

        await user.type(await screen.findByLabelText('Email'), 'ana@example.com');
        await user.type(screen.getByLabelText('Password'), 'Wrong#2026');
        await user.click(screen.getByRole('button', { name: 'Log in' }));
        const wrongPassword = (await screen.findByRole('alert')).textContent;

        await user.clear(screen.getByLabelText('Email'));
        await user.type(screen.getByLabelText('Email'), 'nobody@example.com');
        await user.clear(screen.getByLabelText('Password'));
        await user.type(screen.getByLabelText('Password'), VALID_PASSWORD);
        await user.click(screen.getByRole('button', { name: 'Log in' }));

        expect(wrongPassword).toBe('Unable to log in. Check your details and try again.');
        expect(await screen.findByRole('alert')).toHaveTextContent(wrongPassword);
    });

    it('sends a logged-in user away from the login page', async () => {
        renderWithProviders(<AppRoutes />, { route: '/login' });
        expect(await screen.findByRole('heading', { name: 'Home' })).toBeInTheDocument();
        expect(screen.queryByRole('heading', { name: 'Log in' })).not.toBeInTheDocument();
    });

    it('keeps the page title for screen readers only, and as the document title', async () => {
        renderWithProviders(<AppRoutes />, { route: '/' });
        expect(await screen.findByRole('heading', { level: 1, name: 'Home' })).toHaveClass('sr-only');
        expect(document.title).toContain('Home');
    });

    it('shows the page title on the second-level pages', async () => {
        renderWithProviders(<AppRoutes />, { route: '/settings' });
        expect(await screen.findByRole('heading', { level: 1, name: 'Settings' })).not.toHaveClass('sr-only');
    });
});

describe('signup', () => {
    it('validates the form, creates the account and opens the login page', async () => {
        const user = userEvent.setup();
        const storage = new MemoryStorage();
        const auth = testAuthService(storage);
        renderWithProviders(<AppRoutes />, { storage, authService: auth, user: null, route: '/signup' });

        await user.click(await screen.findByRole('button', { name: 'Sign up' }));
        expect(screen.getAllByText('This field is required.')).toHaveLength(5);

        // The password and its repetition are shown and hidden together.
        const showRepeat = screen.getAllByRole('button', { name: 'Show password' })[1];
        await user.click(showRepeat!);
        expect(screen.getByLabelText('Password')).toHaveAttribute('type', 'text');
        expect(screen.getByLabelText('Repeat password')).toHaveAttribute('type', 'text');
        await user.click(screen.getAllByRole('button', { name: 'Hide password' })[0]!);
        expect(screen.getByLabelText('Password')).toHaveAttribute('type', 'password');
        expect(screen.getByLabelText('Repeat password')).toHaveAttribute('type', 'password');

        await user.type(screen.getByLabelText('Name'), 'Ana');
        await user.type(screen.getByLabelText('Surname'), 'Pi');
        await user.type(screen.getByLabelText('Email'), 'ana@example');
        await user.type(screen.getByLabelText('Password'), 'poker2026');
        await user.type(screen.getByLabelText('Repeat password'), 'poker');
        expect(screen.getByText('Enter a valid email address.')).toBeInTheDocument();
        expect(screen.getByText('The password does not meet every rule.')).toBeInTheDocument();
        expect(screen.getByText('The passwords do not match.')).toBeInTheDocument();
        expect(screen.getByText('An uppercase letter').closest('li')).toHaveTextContent('(missing)');
        expect(screen.getByText('A number').closest('li')).toHaveTextContent('(met)');

        await user.type(screen.getByLabelText('Email'), '.com');
        await user.clear(screen.getByLabelText('Password'));
        await user.type(screen.getByLabelText('Password'), VALID_PASSWORD);
        await user.clear(screen.getByLabelText('Repeat password'));
        await user.type(screen.getByLabelText('Repeat password'), VALID_PASSWORD);
        await user.click(screen.getByRole('button', { name: 'Sign up' }));

        // Signup does not log in: the login page opens with a notice.
        expect(await screen.findByText('Account created. You can log in now.')).toBeInTheDocument();
        expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument();
        expect(await auth.currentUser()).toBeNull();

        await user.type(screen.getByLabelText('Email'), 'ana@example.com');
        await user.type(screen.getByLabelText('Password'), VALID_PASSWORD);
        await user.click(screen.getByRole('button', { name: 'Log in' }));
        expect(await screen.findByRole('button', { name: 'Account menu of Ana Pi' })).toBeInTheDocument();
        expect(await screen.findByRole('heading', { name: 'Home' })).toBeInTheDocument();
    });

    it('tells when the email already has an account', async () => {
        const user = userEvent.setup();
        const { storage, auth } = await withAccount();
        renderWithProviders(<AppRoutes />, { storage, authService: auth, user: null, route: '/signup' });

        await user.type(await screen.findByLabelText('Name'), 'Ana');
        await user.type(screen.getByLabelText('Surname'), 'Pi');
        await user.type(screen.getByLabelText('Email'), 'Ana@Example.com');
        await user.type(screen.getByLabelText('Password'), VALID_PASSWORD);
        await user.type(screen.getByLabelText('Repeat password'), VALID_PASSWORD);
        await user.click(screen.getByRole('button', { name: 'Sign up' }));

        expect(await screen.findByText('An account with this email already exists.')).toBeInTheDocument();
    });
});

describe('forgot password', () => {
    it('sets a new password and returns to the login page with a notice', async () => {
        const user = userEvent.setup();
        const { storage, auth } = await withAccount();
        renderWithProviders(<AppRoutes />, { storage, authService: auth, user: null, route: '/login' });

        await user.click(await screen.findByRole('link', { name: 'Forgot your password?' }));
        expect(await screen.findByText(/no email is sent/)).toBeInTheDocument();
        await user.type(screen.getByLabelText('Email'), 'nobody@example.com');
        await user.type(screen.getByLabelText('New password'), 'NewPass#1');
        await user.type(screen.getByLabelText('Repeat password'), 'NewPass#1');
        await user.click(screen.getByRole('button', { name: 'Set new password' }));
        expect(await screen.findByRole('alert')).toHaveTextContent(
            'Unable to reset the password. Check your details and try again.',
        );

        await user.clear(screen.getByLabelText('Email'));
        await user.type(screen.getByLabelText('Email'), 'ana@example.com');
        await user.click(screen.getByRole('button', { name: 'Set new password' }));

        expect(await screen.findByText('Password updated. You can log in now.')).toBeInTheDocument();
        await user.type(screen.getByLabelText('Email'), 'ana@example.com');
        await user.type(screen.getByLabelText('Password'), 'NewPass#1');
        await user.click(screen.getByRole('button', { name: 'Log in' }));
        expect(await screen.findByRole('button', { name: 'Account menu of Ana Pi' })).toBeInTheDocument();
    });
});

describe('preferences per user', () => {
    it('switches to the user preferences on login and keeps the last ones on the device after logout', async () => {
        const user = userEvent.setup();
        const { storage, auth } = await withAccount();
        const ana = (await auth.logIn(ANA.email, ANA.password)).id;
        await auth.logOut();
        await storage.set(preferencesKey(ana), JSON.stringify({ theme: 'light', language: 'es' }));
        renderWithProviders(<AppRoutes />, { storage, authService: auth, user: null, route: '/login' });

        await user.click(screen.getByRole('button', { name: 'ES' }));
        expect(await screen.findByRole('heading', { name: 'Iniciar sesión' })).toBeInTheDocument();
        await user.click(screen.getByRole('button', { name: 'EN' }));
        expect(document.documentElement.dataset.theme).toBe('dark');

        await user.type(screen.getByLabelText('Email'), ANA.email);
        await user.type(screen.getByLabelText('Password'), ANA.password);
        await user.click(screen.getByRole('button', { name: 'Log in' }));

        // Ana's own preferences: light and Spanish, mirrored to the device.
        expect((await screen.findAllByRole('button', { name: 'Menú de la cuenta de Ana Pi' }))[0]).toBeInTheDocument();
        expect(document.documentElement.dataset.theme).toBe('light');
        expect(storage.values.get(preferencesKey('device'))).toBe('{"theme":"light","language":"es"}');

        await user.click(screen.getAllByRole('button', { name: 'Menú de la cuenta de Ana Pi' })[0]!);
        await user.click(screen.getByRole('menuitem', { name: 'Cerrar sesión' }));
        expect(await screen.findByRole('heading', { name: 'Iniciar sesión' })).toBeInTheDocument();
        expect(document.documentElement.dataset.theme).toBe('light');
    });
});

describe('profile and settings', () => {
    it('edits the name, keeps the email fixed and changes the password', async () => {
        const user = userEvent.setup();
        const { storage, auth } = await withAccount();
        const account = await auth.logIn(ANA.email, ANA.password);
        renderWithProviders(<AppRoutes />, { storage, authService: auth, user: account, route: '/profile' });

        // The account was created just now: the date is today's.
        const created = new Intl.DateTimeFormat('en', { dateStyle: 'long' }).format(new Date(account.createdAt));
        expect(await screen.findByText(`Member since ${created}`)).toBeInTheDocument();
        expect(screen.getByLabelText('Email')).toHaveAttribute('readonly');
        expect(screen.getByLabelText('Email')).toHaveValue('ana@example.com');

        await user.clear(screen.getByLabelText('Name'));
        await user.type(screen.getByLabelText('Name'), 'Anna');
        await user.click(screen.getByRole('button', { name: 'Save changes' }));
        expect(await screen.findByText('Profile saved.')).toBeInTheDocument();
        expect(screen.getAllByRole('button', { name: 'Account menu of Anna Pi' })[0]!).toBeInTheDocument();

        const passwordForm = screen.getByRole('heading', { name: 'Change password' }).closest('form')!;
        const inForm = within(passwordForm);
        await user.type(inForm.getByLabelText('Current password'), 'Wrong#2026');
        await user.type(inForm.getByLabelText('New password'), 'NewPass#1');
        await user.type(inForm.getByLabelText('Repeat password'), 'NewPass#1');
        await user.click(inForm.getByRole('button', { name: 'Change password' }));
        expect(await inForm.findByText('The current password is not correct.')).toBeInTheDocument();

        await user.clear(inForm.getByLabelText('Current password'));
        await user.type(inForm.getByLabelText('Current password'), VALID_PASSWORD);
        await user.click(inForm.getByRole('button', { name: 'Change password' }));
        expect(await inForm.findByText('Password changed.')).toBeInTheDocument();
        expect(inForm.getByLabelText('Current password')).toHaveValue('');

        await auth.logOut();
        expect(await auth.logIn(ANA.email, 'NewPass#1')).toMatchObject({ name: 'Anna' });
    });

    it('changes the theme and language at once and saves them for the user', async () => {
        const user = userEvent.setup();
        const { storage, auth } = await withAccount();
        const account = await auth.logIn(ANA.email, ANA.password);
        renderWithProviders(<AppRoutes />, { storage, authService: auth, user: account, route: '/settings' });

        await user.click(await screen.findByRole('button', { name: 'Light' }));
        await user.click(screen.getByRole('button', { name: 'Español' }));

        expect(screen.getAllByRole('heading', { name: 'Ajustes' })).not.toHaveLength(0);
        expect(screen.getByRole('button', { name: 'Claro' })).toHaveAttribute('aria-pressed', 'true');
        expect(document.documentElement.dataset.theme).toBe('light');
        expect(storage.values.get(preferencesKey(account.id))).toBe('{"theme":"light","language":"es"}');
    });
});
