import { renderHook, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { MENU } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import { useMainMenu } from './useMainMenu';

describe('useMainMenu', () => {
    it('loads the main menu once', async () => {
        const fetchMock = mockApi({ '/api/menus/MMAIN': MENU });
        const { result, rerender } = renderHook(() => useMainMenu());
        await waitFor(() => expect(result.current.data).toEqual(MENU));
        rerender();
        expect(fetchMock).toHaveBeenCalledTimes(1);
    });

    it('ends in the error state when the menu is missing', async () => {
        mockApi({});
        const { result } = renderHook(() => useMainMenu());
        await waitFor(() => expect(result.current.status).toBe('error'));
        expect(result.current.error?.kind).toBe('notFound');
    });
});
