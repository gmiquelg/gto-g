import { useCallback, useEffect, useEffectEvent, useState } from 'react';
import { ApiError } from '@/Api/Http';
import { isAbort } from './IsAbort';

/**
 * State of data loaded from the backend:
 * - `idle`: nothing to load yet (no key).
 * - `loading`: the request is running (first load, a new key, or a retry).
 * - `ready`: `data` holds the answer. `error`: `error` says why it failed.
 */
export type RequestState<T> =
    | { status: 'idle' | 'loading'; data: undefined; error: null }
    | { status: 'ready'; data: T; error: null }
    | { status: 'error'; data: undefined; error: ApiError };

export type Request<T> = RequestState<T> & {
    /** Loads the current key again. */
    retry: () => void;
    /** Changes the loaded data of `key` (e.g. after a save). Does nothing if that key is not loaded any more. */
    update: (key: RequestKey, change: (data: T) => T) => void;
};

/** What to load. A change of key loads again; `null` loads nothing. */
export type RequestKey = string | number;

interface Settled<T> {
    key: RequestKey;
    attempt: number;
    state: RequestState<T>;
}

const IDLE = { status: 'idle', data: undefined, error: null } as const;
const LOADING = { status: 'loading', data: undefined, error: null } as const;

function asApiError(error: unknown): ApiError {
    if (error instanceof ApiError) return error;
    return new ApiError('invalidData', error instanceof Error ? error.message : String(error));
}

/**
 * Loads `load(key)` when the key is set or changes, cancels it on unmount or when the key changes, and keeps the
 * outcome of the latest request only. Every data hook uses it, so every area has the same loading and error states.
 */
export function useRequest<K extends RequestKey, T>(
    key: K | null,
    load: (key: K, signal: AbortSignal) => Promise<T>,
): Request<T> {
    const [attempt, setAttempt] = useState(0);
    const [settled, setSettled] = useState<Settled<T> | null>(null);
    const run = useEffectEvent((current: K, signal: AbortSignal) => load(current, signal));

    useEffect(() => {
        if (key === null) return;
        const controller = new AbortController();
        run(key, controller.signal).then(
            (data) => setSettled({ key, attempt, state: { status: 'ready', data, error: null } }),
            (error: unknown) => {
                if (isAbort(error)) return;
                setSettled({ key, attempt, state: { status: 'error', data: undefined, error: asApiError(error) } });
            },
        );
        return () => controller.abort();
    }, [key, attempt]);

    const retry = useCallback(() => setAttempt((current) => current + 1), []);

    const update = useCallback((target: RequestKey, change: (data: T) => T) => {
        setSettled((current) =>
            current?.key === target && current.state.status === 'ready'
                ? { ...current, state: { ...current.state, data: change(current.state.data) } }
                : current,
        );
    }, []);

    // An outcome counts only for the current key and attempt; anything older means a new request is running.
    let state: RequestState<T> = IDLE;
    if (key !== null) state = settled?.key === key && settled.attempt === attempt ? settled.state : LOADING;
    return { ...state, retry, update };
}
