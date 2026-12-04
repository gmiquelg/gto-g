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

    it('ends in the error state when the answer is not a list', async () => {
        mockApi({ '/api/positions': { status: 'not a list' } });
        const { result } = renderHook(() => usePositions());
        await waitFor(() => expect(result.current.status).toBe('error'));
        expect(result.current.error?.kind).toBe('invalidData');
    });
});
