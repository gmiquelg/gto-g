import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { MENU } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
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

    it('shows the menu in Spanish and keeps plain database names', async () => {
        mockApi({ '/api/menus/MMAIN': [...MENU, { id: 4, name: 'Ranges', route: '/ranges', icon: null, order: 4 }] });
        renderWithProviders(<HeaderMenu />, { preferences: { language: 'es' } });

        const navigation = screen.getByRole('navigation');
        expect(await within(navigation).findByRole('link', { name: 'Entrenador' })).toHaveAttribute('href', '/trainer');
        expect(within(navigation).getByRole('link', { name: 'Estudio' })).toBeInTheDocument();
        expect(within(navigation).getByRole('link', { name: 'Ranges' })).toBeInTheDocument();
    });
});
