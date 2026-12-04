import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { MENU, POSITIONS } from '@/Test/Fixtures';
import { mockApi, NEVER, offlineApi } from '@/Test/MockApi';
import { renderWithProviders } from '@/Test/Render';
import Train from './Train';

describe('Train page', () => {
    it('starts a hand, plays it, deals the next one and stops', async () => {
        const user = userEvent.setup({ skipHover: true });
        mockApi({ '/api/menus/MMAIN': MENU, '/api/positions': POSITIONS });
        // Seats: hero UTG (0), villain BB (5). The rest of the draws shuffle the deck.
        vi.spyOn(Math, 'random').mockReturnValue(0);
        renderWithProviders(<Train />);

        // Pick the hero seat (UTG) before starting.
        const utgSeat = (await screen.findByText('UTG')).closest('[data-testid^="seat-"]') as HTMLElement;
        await user.hover(utgSeat);
        await user.click(within(utgSeat).getByRole('button', { name: 'Hero' }));
        expect(within(utgSeat).getByText('Hero')).toBeInTheDocument();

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
        expect(within(utgSeat).getByText('Hero')).toBeInTheDocument();
    });

    it('shows the villain open and the call option when the villain acts first', async () => {
        const user = userEvent.setup({ skipHover: true });
        mockApi({ '/api/menus/MMAIN': MENU, '/api/positions': POSITIONS });
        vi.spyOn(Math, 'random').mockReturnValue(0);
        renderWithProviders(<Train />);

        const bbSeat = (await screen.findByText('BB')).closest('[data-testid^="seat-"]') as HTMLElement;
        await user.hover(bbSeat);
        await user.click(within(bbSeat).getByRole('button', { name: 'Hero' }));
        await user.click(screen.getByRole('button', { name: 'START' }));

        expect(screen.getByText('Raise 3BB')).toBeInTheDocument();
        expect(screen.getByText('Pot: 4.5BB')).toBeInTheDocument();
        await user.click(screen.getByRole('button', { name: 'CALL 3BB' }));
        expect(screen.getByText('You called 3BB. Pot: 7.5BB')).toBeInTheDocument();
    });

    it('plays in Spanish', async () => {
        const user = userEvent.setup({ skipHover: true });
        mockApi({ '/api/menus/MMAIN': MENU, '/api/positions': POSITIONS });
        vi.spyOn(Math, 'random').mockReturnValue(0);
        renderWithProviders(<Train />, { preferences: { language: 'es' } });

        const bbSeat = (await screen.findByText('BB')).closest('[data-testid^="seat-"]') as HTMLElement;
        await user.hover(bbSeat);
        await user.click(within(bbSeat).getByRole('button', { name: 'Héroe' }));
        await user.click(screen.getByRole('button', { name: 'EMPEZAR' }));

        expect(screen.getByText('Sube 3BB')).toBeInTheDocument();
        await user.click(screen.getByRole('button', { name: 'IGUALAR 3BB' }));
        expect(screen.getByText('Has igualado 3BB. Bote: 7.5BB')).toBeInTheDocument();
        expect(document.title).toBe('Entrenador | GTO-G');
    });

    it('shows the seats as skeletons while the positions load, with START disabled', () => {
        mockApi({ '/api/positions': NEVER });
        renderWithProviders(<Train />);

        expect(screen.getByRole('status', { name: 'Loading' })).toBeInTheDocument();
        expect(screen.queryByTestId('seat-0')).not.toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'START' })).toBeDisabled();
    });

    it('shows an error with Retry when the positions fail, and loads them again', async () => {
        const user = userEvent.setup({ skipHover: true });
        offlineApi();
        renderWithProviders(<Train />);

        expect(await screen.findByRole('alert')).toHaveTextContent(
            'The server did not answer. Check your connection and try again.',
        );
        expect(screen.getByRole('button', { name: 'START' })).toBeDisabled();

        mockApi({ '/api/positions': POSITIONS });
        await user.click(screen.getByRole('button', { name: 'Retry' }));
        expect(await screen.findByText('UTG')).toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'START' })).toBeEnabled();
    });
});
