import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { renderWithProviders } from '@/Test/Render';
import TextField from './TextField';

describe('TextField', () => {
    it('shows and hides a password with its own button', async () => {
        const user = userEvent.setup();
        renderWithProviders(<TextField label="Password" type="password" value="Poker#2026" onChange={() => {}} />);
        const input = screen.getByLabelText('Password');
        expect(input).toHaveAttribute('type', 'password');

        await user.click(screen.getByRole('button', { name: 'Show password' }));
        expect(input).toHaveAttribute('type', 'text');
        expect(screen.getByRole('button', { name: 'Hide password' })).toHaveAttribute('aria-pressed', 'true');

        await user.click(screen.getByRole('button', { name: 'Hide password' }));
        expect(input).toHaveAttribute('type', 'password');
    });

    it('has no show button on other fields', () => {
        renderWithProviders(<TextField label="Email" type="email" value="" onChange={() => {}} />);
        expect(screen.queryByRole('button')).not.toBeInTheDocument();
    });
});
