import { renderHook, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { POSITIONS } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import { usePositions } from './usePositions';

describe('usePositions', () => {
    it('loads positions', async () => {
        mockApi({ '/api/positions': POSITIONS });
        const { result } = renderHook(() => usePositions());
        expect(result.current.loading).toBe(true);
        await waitFor(() => expect(result.current).toEqual({ positions: POSITIONS, loading: false }));
    });

    it('stops loading on error', async () => {
        mockApi({ '/api/positions': { status: 'not a list' } });
        vi.spyOn(console, 'error').mockImplementation(() => {});
        const { result } = renderHook(() => usePositions());
        await waitFor(() => expect(result.current).toEqual({ positions: [], loading: false }));
    });
});
