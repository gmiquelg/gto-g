import { act, renderHook, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { POSITIONS, RANGE_ACTIONS, RANGES } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import { useRangeEditor } from './useRangeEditor';

function studyApi() {
    return mockApi({
        '/api/positions': POSITIONS,
        '/api/study/ranges?heroPositionId=1': RANGES,
        '/api/study/ranges?heroPositionId=2': [],
        '/api/study/ranges/10/actions': RANGE_ACTIONS,
        'PUT /api/study/ranges/10/hands/14/actions': () => ({
            body: [{ id: 9, rangeId: 10, handId: 14, action: 'fold', frequency: 100 }],
        }),
    });
}

describe('useRangeEditor', () => {
    it('goes from position to range to actions', async () => {
        studyApi();
        const { result } = renderHook(() => useRangeEditor());
        await waitFor(() => expect(result.current.positions).toEqual(POSITIONS));

        act(() => result.current.selectPosition(POSITIONS[0]!));
        await waitFor(() => expect(result.current.ranges).toEqual(RANGES));
        expect(result.current.selectedRange).toBeNull();

        act(() => result.current.selectRange(RANGES[0]!));
        await waitFor(() => expect(result.current.rangeActions).toEqual(RANGE_ACTIONS));
    });

    it('clears the range when another position is selected', async () => {
        studyApi();
        const { result } = renderHook(() => useRangeEditor());
        await waitFor(() => expect(result.current.positions).toHaveLength(6));
        act(() => result.current.selectPosition(POSITIONS[0]!));
        await waitFor(() => expect(result.current.ranges).toHaveLength(2));
        act(() => result.current.selectRange(RANGES[0]!));
        await waitFor(() => expect(result.current.rangeActions).toHaveLength(3));

        act(() => result.current.selectPosition(POSITIONS[1]!));
        await waitFor(() => expect(result.current.selectedRange).toBeNull());
        expect(result.current.ranges).toEqual([]);
        expect(result.current.rangeActions).toEqual([]);
    });

    it('replaces the saved hand only', async () => {
        studyApi();
        const { result } = renderHook(() => useRangeEditor());
        await waitFor(() => expect(result.current.positions).toHaveLength(6));
        act(() => result.current.selectPosition(POSITIONS[0]!));
        await waitFor(() => expect(result.current.ranges).toHaveLength(2));
        act(() => result.current.selectRange(RANGES[0]!));
        await waitFor(() => expect(result.current.rangeActions).toHaveLength(3));

        await act(() => result.current.saveHand(14, [{ action: 'fold', frequency: 100 }]));
        expect(result.current.rangeActions).toEqual([
            RANGE_ACTIONS[0],
            { id: 9, rangeId: 10, handId: 14, action: 'fold', frequency: 100 },
        ]);
    });

    it('rejects with the backend message when saving fails', async () => {
        studyApi();
        const { result } = renderHook(() => useRangeEditor());
        await waitFor(() => expect(result.current.positions).toHaveLength(6));
        act(() => result.current.selectPosition(POSITIONS[0]!));
        await waitFor(() => expect(result.current.ranges).toHaveLength(2));
        act(() => result.current.selectRange(RANGES[0]!));
        await waitFor(() => expect(result.current.rangeActions).toHaveLength(3));

        await expect(result.current.saveHand(1, [{ action: 'fold', frequency: 100 }])).rejects.toThrow(
            'Resource not found',
        );
        expect(result.current.rangeActions).toEqual(RANGE_ACTIONS);
    });
});
