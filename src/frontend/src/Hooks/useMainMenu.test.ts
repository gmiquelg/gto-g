import { renderHook, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { MENU } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import { useMainMenu } from './useMainMenu';

describe('useMainMenu', () => {
    it('loads the main menu once', async () => {
        const fetchMock = mockApi({ '/api/menus/MMAIN': MENU });
        const { result, rerender } = renderHook(() => useMainMenu());
        await waitFor(() => expect(result.current).toEqual(MENU));
        rerender();
        expect(fetchMock).toHaveBeenCalledTimes(1);
    });

    it('stays empty and logs when the menu is missing', async () => {
        mockApi({});
        const log = vi.spyOn(console, 'error').mockImplementation(() => {});
        const { result } = renderHook(() => useMainMenu());
        await waitFor(() => expect(log).toHaveBeenCalledWith('Failed to fetch menu', expect.anything()));
        expect(result.current).toEqual([]);
    });
});
