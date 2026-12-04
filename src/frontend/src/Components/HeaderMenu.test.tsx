import { render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { describe, expect, it } from 'vitest';
import { MENU } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import HeaderMenu from './HeaderMenu';

describe('HeaderMenu', () => {
    it('renders the database menu items with their routes', async () => {
        mockApi({ '/api/menus/MMAIN': MENU });
        render(
            <MemoryRouter>
                <HeaderMenu />
            </MemoryRouter>,
        );

        const [desktop, mobile] = screen.getAllByRole('navigation');
        expect(await within(desktop!).findByRole('link', { name: 'Trainer' })).toHaveAttribute('href', '/trainer');
        expect(within(desktop!).getByRole('link', { name: 'Study' })).toHaveAttribute('href', '/study');
        expect(within(mobile!).getByRole('link', { name: 'Home' })).toHaveAttribute('href', '/');
        expect(within(desktop!).getByText('Miquel G')).toBeInTheDocument();
    });
});
