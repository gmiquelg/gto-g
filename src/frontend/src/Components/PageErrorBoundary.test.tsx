import { screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { renderWithProviders } from '@/Test/Render';
import PageErrorBoundary from './PageErrorBoundary';

const Broken = () => {
    throw new Error('Render failed');
};

describe('PageErrorBoundary', () => {
    it('shows a message with a reload button instead of a blank page', () => {
        vi.spyOn(console, 'error').mockImplementation(() => {});
        renderWithProviders(
            <PageErrorBoundary>
                <Broken />
            </PageErrorBoundary>,
        );

        expect(screen.getByRole('heading', { name: 'Something went wrong' })).toBeInTheDocument();
        expect(screen.getByText('This page could not be shown.')).toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'Reload page' })).toBeInTheDocument();
    });
});
