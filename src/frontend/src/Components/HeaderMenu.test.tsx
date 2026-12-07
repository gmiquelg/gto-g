import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { MENU } from '@/Test/Fixtures';
import { mockApi, NEVER } from '@/Test/MockApi';
import { renderWithProviders } from '@/Test/Render';
import HeaderMenu from './HeaderMenu';

describe('HeaderMenu', () => {
    it('renders the database menu items with their routes, the current one marked', async () => {
        mockApi({ '/api/menus/MMAIN': MENU });
        renderWithProviders(<HeaderMenu />, { route: '/study' });

        const navigation = screen.getByRole('navigation');
        expect(await within(navigation).findByRole('link', { name: 'Trainer' })).toHaveAttribute('href', '/trainer');
        expect(within(navigation).getByRole('link', { name: 'Home' })).toHaveAttribute('href', '/');
        expect(within(navigation).getByRole('link', { name: 'Study' })).toHaveAttribute('aria-current', 'page');
        expect(within(navigation).getByRole('link', { name: 'Home' })).not.toHaveAttribute('aria-current');
        expect(screen.getByRole('button', { name: 'Account menu of Miquel Gibert' })).toHaveTextContent('Miquel G');
    });

    it('keeps each item named when narrow screens show only its icon', async () => {
        mockApi({ '/api/menus/MMAIN': MENU });
        renderWithProviders(<HeaderMenu />, { preferences: { language: 'es' } });

        const navigation = screen.getByRole('navigation');
        const trainer = await within(navigation).findByRole('link', { name: 'Entrenador' });
        expect(trainer).toHaveAttribute('aria-label', 'Entrenador');
        expect(trainer).toHaveAttribute('title', 'Entrenador');
        expect(within(trainer).getByText('Entrenador')).toHaveClass('hidden', 'sm:inline');
    });

    it('shows the menu in Spanish and keeps plain database names', async () => {
        mockApi({ '/api/menus/MMAIN': [...MENU, { id: 4, name: 'Ranges', route: '/ranges', icon: null, order: 4 }] });
        renderWithProviders(<HeaderMenu />, { preferences: { language: 'es' } });

        const navigation = screen.getByRole('navigation');
        expect(await within(navigation).findByRole('link', { name: 'Entrenador' })).toHaveAttribute('href', '/trainer');
        expect(within(navigation).getByRole('link', { name: 'Estudio' })).toBeInTheDocument();
        expect(within(navigation).getByRole('link', { name: 'Ranges' })).toBeInTheDocument();
    });

    it('shows skeletons while the menu loads', () => {
        mockApi({ '/api/menus/MMAIN': NEVER });
        renderWithProviders(<HeaderMenu />);

        const navigation = screen.getByRole('navigation');
        expect(within(navigation).getByRole('status', { name: 'Loading' })).toBeInTheDocument();
        expect(within(navigation).queryByRole('link')).not.toBeInTheDocument();
    });

    it('shows an error with Retry when the menu fails, and loads it again', async () => {
        const user = userEvent.setup();
        mockApi({});
        renderWithProviders(<HeaderMenu />);

        const navigation = screen.getByRole('navigation');
        expect(await within(navigation).findByRole('alert')).toHaveTextContent('This could not be loaded. Try again.');

        mockApi({ '/api/menus/MMAIN': MENU });
        await user.click(within(navigation).getByRole('button', { name: 'Retry' }));
        expect(await within(navigation).findByRole('link', { name: 'Trainer' })).toBeInTheDocument();
        expect(within(navigation).queryByRole('alert')).not.toBeInTheDocument();
    });
});
