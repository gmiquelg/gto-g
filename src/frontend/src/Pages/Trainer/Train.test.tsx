import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { describe, expect, it, vi } from 'vitest';
import { MENU, POSITIONS } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import Train from './Train';

describe('Train page', () => {
    it('starts a hand, plays it, deals the next one and stops', async () => {
        const user = userEvent.setup({ skipHover: true });
        mockApi({ '/api/menus/MMAIN': MENU, '/api/positions': POSITIONS });
        // Seats: hero UTG (0), villain BB (5). The rest of the draws shuffle the deck.
        vi.spyOn(Math, 'random').mockReturnValue(0);
        render(
            <MemoryRouter>
                <Train />
            </MemoryRouter>,
        );

        // Pick the hero seat (UTG) before starting.
        const utgSeat = (await screen.findByText('UTG')).closest('[data-testid^="seat-"]') as HTMLElement;
        await user.hover(utgSeat);
        await user.click(within(utgSeat).getByRole('button', { name: 'HERO' }));
        expect(within(utgSeat).getByText('hero')).toBeInTheDocument();

        await user.click(screen.getByRole('button', { name: 'Flop' }));
        expect(screen.getByRole('button', { name: 'Flop' })).toHaveAttribute('aria-pressed', 'true');

        await user.click(screen.getByRole('button', { name: 'START' }));
        expect(screen.getByText('Pot: 1.5BB')).toBeInTheDocument();
        expect(screen.getAllByTestId('card')).toHaveLength(2);
        expect(screen.getAllByTestId('empty-card')).toHaveLength(5);
        expect(screen.queryByRole('button', { name: /CALL/ })).not.toBeInTheDocument();

        await user.click(screen.getByRole('button', { name: 'FOLD' }));
        expect(screen.getByText('You folded.')).toBeInTheDocument();

        await user.click(screen.getByRole('button', { name: 'NEXT HAND' }));
        expect(screen.getByRole('button', { name: 'RAISE' })).toBeInTheDocument();

        await user.click(screen.getByRole('button', { name: 'STOP' }));
        expect(screen.getByRole('button', { name: 'START' })).toBeInTheDocument();
        expect(screen.queryAllByTestId('card')).toHaveLength(0);
        expect(within(utgSeat).getByText('hero')).toBeInTheDocument();
    });

    it('shows the villain open and the call option when the villain acts first', async () => {
        const user = userEvent.setup({ skipHover: true });
        mockApi({ '/api/menus/MMAIN': MENU, '/api/positions': POSITIONS });
        vi.spyOn(Math, 'random').mockReturnValue(0);
        render(
            <MemoryRouter>
                <Train />
            </MemoryRouter>,
        );

        const bbSeat = (await screen.findByText('BB')).closest('[data-testid^="seat-"]') as HTMLElement;
        await user.hover(bbSeat);
        await user.click(within(bbSeat).getByRole('button', { name: 'HERO' }));
        await user.click(screen.getByRole('button', { name: 'START' }));

        expect(screen.getByText('Raise 3BB')).toBeInTheDocument();
        expect(screen.getByText('Pot: 4.5BB')).toBeInTheDocument();
        await user.click(screen.getByRole('button', { name: 'CALL 3BB' }));
        expect(screen.getByText('You called 3BB. Pot: 7.5BB')).toBeInTheDocument();
    });
});
