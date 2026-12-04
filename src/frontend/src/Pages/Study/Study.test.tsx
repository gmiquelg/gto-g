import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { MENU, POSITIONS, RANGE_ACTIONS, RANGES } from '@/Test/Fixtures';
import { mockApi, NEVER, offlineApi } from '@/Test/MockApi';
import { renderWithProviders } from '@/Test/Render';
import Study from './Study';

describe('Study page', () => {
    it('selects a position and a range, then edits and saves a hand', async () => {
        const user = userEvent.setup();
        mockApi({
            '/api/menus/MMAIN': MENU,
            '/api/positions': POSITIONS,
            '/api/study/ranges?heroPositionId=1': RANGES,
            '/api/study/ranges/10/actions': RANGE_ACTIONS,
            'PUT /api/study/ranges/10/hands/92/actions': () => ({
                body: [{ id: 20, rangeId: 10, handId: 92, action: 'call', frequency: 100 }],
            }),
        });
        renderWithProviders(<Study />);

        await user.click(await screen.findByRole('button', { name: 'UTG' }));
        expect(screen.getByRole('button', { name: 'UTG' })).toHaveAttribute('aria-pressed', 'true');

        await user.click(await screen.findByRole('button', { name: 'RFI' }));
        expect(screen.getByRole('button', { name: 'vs BTN 3bet' })).toBeInTheDocument();
        await screen.findByTestId('segment-call');

        await user.click(screen.getByRole('button', { name: 'AKo' }));
        await user.type(screen.getByLabelText('Call'), '100');
        await user.click(screen.getByRole('button', { name: 'Save' }));

        const ako = await screen.findByRole('button', { name: 'AKo' });
        expect(await within(ako).findByTestId('segment-call')).toHaveStyle({ width: '100%' });
        expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
        expect(document.title).toBe('Study | GTO-G');
    });

    it('shows skeletons while the positions load, and Retry when they fail', async () => {
        const user = userEvent.setup();
        mockApi({ '/api/positions': NEVER });
        const view = renderWithProviders(<Study />);
        expect(screen.getByRole('status', { name: 'Loading' })).toBeInTheDocument();
        view.unmount();

        offlineApi();
        renderWithProviders(<Study />);
        expect(await screen.findByRole('alert')).toHaveTextContent(
            'The server did not answer. Check your connection and try again.',
        );

        mockApi({ '/api/positions': POSITIONS });
        await user.click(screen.getByRole('button', { name: 'Retry' }));
        expect(await screen.findByRole('button', { name: 'UTG' })).toBeInTheDocument();
    });

    it('tells when a position has no ranges', async () => {
        const user = userEvent.setup();
        mockApi({ '/api/positions': POSITIONS, '/api/study/ranges?heroPositionId=2': [] });
        renderWithProviders(<Study />);

        await user.click(await screen.findByRole('button', { name: 'MP' }));
        expect(await screen.findByText('There are no ranges for this position yet.')).toBeInTheDocument();
    });

    it('shows the grid skeleton while the hands load, and Retry when they fail', async () => {
        const user = userEvent.setup();
        mockApi({
            '/api/positions': POSITIONS,
            '/api/study/ranges?heroPositionId=1': RANGES,
            '/api/study/ranges/10/actions': NEVER,
        });
        renderWithProviders(<Study />);
        await user.click(await screen.findByRole('button', { name: 'UTG' }));
        await user.click(await screen.findByRole('button', { name: 'RFI' }));

        expect(screen.getByRole('status', { name: 'Loading' })).toBeInTheDocument();
        expect(screen.getByText('Legend')).toBeInTheDocument();
        expect(screen.queryByRole('button', { name: 'AKo' })).not.toBeInTheDocument();

        // The other range fails: an error with Retry in place of the grid; the buttons above keep working.
        await user.click(screen.getByRole('button', { name: 'vs BTN 3bet' }));
        expect(await screen.findByRole('alert')).toHaveTextContent('This could not be loaded. Try again.');
        expect(screen.getByRole('button', { name: 'Retry' })).toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'RFI' })).toBeEnabled();
    });
});
