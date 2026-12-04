import { act, renderHook, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { ApiError } from '@/Api/Http';
import { useRequest, type RequestKey } from './useRequest';

/** A load whose answers the test settles one by one. */
function controlledLoad() {
    const calls: {
        key: RequestKey;
        signal: AbortSignal;
        resolve: (v: string) => void;
        reject: (e: unknown) => void;
    }[] = [];
    const load = vi.fn(
        (key: RequestKey, signal: AbortSignal) =>
            new Promise<string>((resolve, reject) => calls.push({ key, signal, resolve, reject })),
    );
    return { load, calls };
}

describe('useRequest', () => {
    it('stays idle without a key', () => {
        const { load } = controlledLoad();
        const { result } = renderHook(() => useRequest(null, load));
        expect(result.current.status).toBe('idle');
        expect(load).not.toHaveBeenCalled();
    });

    it('is ready at once, without loading, when the data is already at hand', () => {
        const load = vi.fn(() => Promise.resolve('loaded'));
        const { result } = renderHook(() => useRequest('a', load, (key) => (key === 'a' ? 'cached' : undefined)));
        expect(result.current.status).toBe('ready');
        expect(result.current.data).toBe('cached');
        expect(load).not.toHaveBeenCalled();
    });

    it('goes from loading to ready', async () => {
        const { load, calls } = controlledLoad();
        const { result } = renderHook(() => useRequest('a', load));
        expect(result.current.status).toBe('loading');

        await act(async () => calls[0]!.resolve('data of a'));
        expect(result.current).toMatchObject({ status: 'ready', data: 'data of a', error: null });
    });

    it('goes from loading to error, and to ready after a retry', async () => {
        const { load, calls } = controlledLoad();
        const { result } = renderHook(() => useRequest('a', load));

        await act(async () => calls[0]!.reject(new ApiError('timeout', 'No answer')));
        expect(result.current.status).toBe('error');
        expect(result.current.error?.kind).toBe('timeout');

        act(() => result.current.retry());
        expect(result.current.status).toBe('loading');
        await waitFor(() => expect(calls).toHaveLength(2));
        await act(async () => calls[1]!.resolve('data of a'));
        expect(result.current).toMatchObject({ status: 'ready', data: 'data of a' });
    });

    it('treats an unexpected failure as invalid data', async () => {
        const { load, calls } = controlledLoad();
        const { result } = renderHook(() => useRequest('a', load));
        await act(async () => calls[0]!.reject(new TypeError('bad')));
        expect(result.current.error).toMatchObject({ kind: 'invalidData', message: 'bad' });
    });

    it('loads again when the key changes, cancels the old request and ignores its answer', async () => {
        const { load, calls } = controlledLoad();
        const { result, rerender } = renderHook(({ key }) => useRequest(key, load), {
            initialProps: { key: 'a' as RequestKey },
        });

        rerender({ key: 'b' });
        expect(calls[0]!.signal.aborted).toBe(true);
        expect(result.current.status).toBe('loading');

        await act(async () => calls[0]!.resolve('late data of a'));
        expect(result.current.status).toBe('loading');
        await act(async () => calls[1]!.resolve('data of b'));
        expect(result.current.data).toBe('data of b');
    });

    it('cancels the request on unmount', () => {
        const { load, calls } = controlledLoad();
        const { unmount } = renderHook(() => useRequest('a', load));
        unmount();
        expect(calls[0]!.signal.aborted).toBe(true);
    });

    it('updates the loaded data of its key only', async () => {
        const { load, calls } = controlledLoad();
        const { result } = renderHook(() => useRequest('a', load));
        await act(async () => calls[0]!.resolve('saved'));

        act(() => result.current.update('other', () => 'wrong'));
        expect(result.current.data).toBe('saved');
        act(() => result.current.update('a', (data) => `${data} twice`));
        expect(result.current.data).toBe('saved twice');
    });
});
