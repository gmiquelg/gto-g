import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { RANGE_ACTIONS } from '@/Test/Fixtures';
import { renderWithProviders } from '@/Test/Render';
import RangeGrid from './RangeGrid';

describe('RangeGrid', () => {
    it('renders 169 cells with proportional action segments', () => {
        renderWithProviders(<RangeGrid rangeActions={RANGE_ACTIONS} onSaveHand={vi.fn()} />);
        expect(screen.getAllByRole('button')).toHaveLength(169);

        const aks = screen.getByRole('button', { name: 'AKs' });
        expect(within(aks).getByTestId('segment-raise')).toHaveStyle({ left: '0%', width: '60%' });
        expect(within(aks).getByTestId('segment-call')).toHaveStyle({ left: '60%', width: '40%' });
        expect(within(screen.getByRole('button', { name: 'AA' })).getByTestId('segment-raise')).toHaveStyle({
            width: '100%',
        });
    });

    it('validates the 100 % total before saving', async () => {
        const user = userEvent.setup();
        const onSaveHand = vi.fn(async () => {});
        renderWithProviders(<RangeGrid rangeActions={RANGE_ACTIONS} onSaveHand={onSaveHand} />);

        await user.click(screen.getByRole('button', { name: 'AKs' }));
        const dialog = screen.getByRole('dialog', { name: 'AKs' });
        expect(within(dialog).getByLabelText('Raise')).toHaveValue(60);
        expect(within(dialog).getByText('Total: 100%')).toBeInTheDocument();

        await user.clear(within(dialog).getByLabelText('Call'));
        expect(within(dialog).getByText('Total: 60%')).toBeInTheDocument();
        expect(within(dialog).getByRole('button', { name: 'Save' })).toBeDisabled();

        await user.type(within(dialog).getByLabelText('Fold'), '40');
        await user.click(within(dialog).getByRole('button', { name: 'Save' }));

        expect(onSaveHand).toHaveBeenCalledWith(14, [
            { action: 'raise', frequency: 60 },
            { action: 'fold', frequency: 40 },
        ]);
        expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    });

    it('keeps the modal open and shows the error when saving fails', async () => {
        const user = userEvent.setup();
        renderWithProviders(
            <RangeGrid
                rangeActions={RANGE_ACTIONS}
                onSaveHand={vi.fn(async () => {
                    throw new Error('Range 10 not found');
                })}
            />,
        );
        await user.click(screen.getByRole('button', { name: 'AA' }));
        await user.click(screen.getByRole('button', { name: 'Save' }));
        expect(await screen.findByText('Save failed: Range 10 not found')).toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'Save' })).toBeEnabled();
    });

    it('closes without saving', async () => {
        const user = userEvent.setup();
        const onSaveHand = vi.fn();
        renderWithProviders(<RangeGrid rangeActions={[]} onSaveHand={onSaveHand} />);
        await user.click(screen.getByRole('button', { name: '72o' }));
        await user.click(screen.getByRole('button', { name: 'Cancel' }));
        expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
        expect(onSaveHand).not.toHaveBeenCalled();
    });
});
