import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { describe, expect, it } from 'vitest';
import { MENU, POSITIONS, RANGE_ACTIONS, RANGES } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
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
        render(
            <MemoryRouter>
                <Study />
            </MemoryRouter>,
        );

        await user.click(await screen.findByRole('button', { name: 'UTG' }));
        expect(screen.getByRole('button', { name: 'UTG' })).toHaveAttribute('aria-pressed', 'true');

        await user.click(await screen.findByRole('button', { name: 'RFI' }));
        expect(screen.getByRole('button', { name: 'vs BTN 3bet' })).toBeInTheDocument();
        await screen.findByTestId('segment-call');

        await user.click(screen.getByRole('button', { name: 'AKo' }));
        await user.type(screen.getByLabelText('call'), '100');
        await user.click(screen.getByRole('button', { name: 'Save' }));

        const ako = await screen.findByRole('button', { name: 'AKo' });
        expect(await within(ako).findByTestId('segment-call')).toHaveStyle({ width: '100%' });
        expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
        expect(document.title).toBe('Study | GTO-G');
    });
});
