import { renderHook, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { POSITIONS } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import { usePositions } from './usePositions';

describe('usePositions', () => {
    it('loads positions', async () => {
        mockApi({ '/api/positions': POSITIONS });
        const { result } = renderHook(() => usePositions());
        expect(result.current.status).toBe('loading');
        await waitFor(() => expect(result.current.data).toEqual(POSITIONS));
        expect(result.current.status).toBe('ready');
    });

    it('loads the positions of a 9-max table, and nothing without a table size', async () => {
        const nine = ['UTG', 'UTG+1', 'UTG+2', 'LJ', 'HJ', 'CO', 'BTN', 'SB', 'BB'].map((name, index) => ({
            id: index + 10,
            name,
            order: index + 1,
        }));
        const fetchMock = mockApi({ '/api/positions?tableSize=9': nine });
        const { result, rerender } = renderHook(({ size }: { size: number | null }) => usePositions(size), {
            initialProps: { size: null as number | null },
        });
        expect(result.current.status).toBe('idle');
        expect(fetchMock).not.toHaveBeenCalled();

        rerender({ size: 9 });
        await waitFor(() => expect(result.current.data).toEqual(nine));
    });

    it('ends in the error state when the answer is not a list', async () => {
        mockApi({ '/api/positions': { status: 'not a list' } });
        const { result } = renderHook(() => usePositions());
        await waitFor(() => expect(result.current.status).toBe('error'));
        expect(result.current.error?.kind).toBe('invalidData');
    });
});
