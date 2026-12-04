import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router';
import { describe, expect, it } from 'vitest';
import { MemoryStorage } from '@/Storage/KeyValueStorage';
import { renderWithProviders, testAuthService, VALID_PASSWORD } from '@/Test/Render';
import UserMenu from './UserMenu';

const Screen = () => (
    <Routes>
        <Route
            path="/"
            element={
                <div>
                    <UserMenu />
                    <p>Outside</p>
                </div>
            }
        />
        <Route path="/profile" element={<p>Profile page</p>} />
        <Route path="/settings" element={<p>Settings page</p>} />
        <Route path="/login" element={<p>Login page</p>} />
    </Routes>
);

const BUTTON = { name: 'Account menu of Miquel Gibert' };

describe('UserMenu', () => {
    it('opens the menu instead of navigating, and closes on an outside click', async () => {
        const user = userEvent.setup();
        renderWithProviders(<Screen />);
        const button = screen.getByRole('button', BUTTON);
        expect(button).toHaveTextContent('Miquel G');
        expect(button).toHaveAttribute('aria-expanded', 'false');

        await user.click(button);
        const menu = screen.getByRole('menu');
        expect(button).toHaveAttribute('aria-expanded', 'true');
        expect(screen.getAllByRole('menuitem').map((item) => item.textContent)).toEqual([
            'Profile',
            'Settings',
            'Log out',
        ]);
        expect(menu).toHaveTextContent('miquel@example.com');

        await user.click(screen.getByText('Outside'));
        expect(screen.queryByRole('menu')).not.toBeInTheDocument();
    });

    it('opens Profile and Settings', async () => {
        const user = userEvent.setup();
        renderWithProviders(<Screen />);

        await user.click(screen.getByRole('button', BUTTON));
        await user.click(screen.getByRole('menuitem', { name: 'Settings' }));
        expect(screen.getByText('Settings page')).toBeInTheDocument();
    });

    it('works with the keyboard', async () => {
        const user = userEvent.setup();
        renderWithProviders(<Screen />);
        const button = screen.getByRole('button', BUTTON);

        button.focus();
        await user.keyboard('{ArrowDown}');
        expect(screen.getByRole('menuitem', { name: 'Profile' })).toHaveFocus();
        await user.keyboard('{ArrowDown}');
        expect(screen.getByRole('menuitem', { name: 'Settings' })).toHaveFocus();
        await user.keyboard('{End}');
        expect(screen.getByRole('menuitem', { name: 'Log out' })).toHaveFocus();
        await user.keyboard('{ArrowDown}');
        expect(screen.getByRole('menuitem', { name: 'Profile' })).toHaveFocus();
        await user.keyboard('{ArrowUp}');
        expect(screen.getByRole('menuitem', { name: 'Log out' })).toHaveFocus();

        await user.keyboard('{Escape}');
        expect(screen.queryByRole('menu')).not.toBeInTheDocument();
        expect(button).toHaveFocus();

        await user.keyboard('{Enter}');
        expect(screen.getByRole('menuitem', { name: 'Profile' })).toHaveFocus();
        await user.keyboard('{Enter}');
        expect(screen.getByText('Profile page')).toBeInTheDocument();
    });

    it('logs out and opens the login page', async () => {
        const user = userEvent.setup();
        const storage = new MemoryStorage();
        const auth = testAuthService(storage);
        const account = await auth.signUp({
            name: 'Ana',
            surname: 'Pi',
            email: 'ana@example.com',
            password: VALID_PASSWORD,
        });
        await auth.logIn(account.email, VALID_PASSWORD);
        renderWithProviders(<Screen />, { storage, authService: auth, user: account });

        await user.click(screen.getByRole('button', { name: 'Account menu of Ana Pi' }));
        await user.click(screen.getByRole('menuitem', { name: 'Log out' }));

        expect(await screen.findByText('Login page')).toBeInTheDocument();
        expect(await auth.currentUser()).toBeNull();
    });
});
