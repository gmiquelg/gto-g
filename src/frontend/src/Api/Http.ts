/**
 * Why a request failed, so the UI can tell the cases apart:
 * - `network`: the server could not be reached. `timeout`: it did not answer in time.
 * - `notFound`: 404. `invalidData`: the answer did not have the expected shape. `server`: any other HTTP error.
 */
export type ApiErrorKind = 'network' | 'timeout' | 'notFound' | 'invalidData' | 'server';

/** A failed request, with the backend's `{"detail": "..."}` message when there is one. */
export class ApiError extends Error {
    readonly kind: ApiErrorKind;
    /** HTTP status, or 0 when there was no HTTP answer. */
    readonly status: number;

    constructor(kind: ApiErrorKind, message: string, status = 0) {
        super(message);
        this.name = 'ApiError';
        this.kind = kind;
        this.status = status;
    }
}

/** Default time a request may take before it fails with a `timeout` error. */
export const DEFAULT_TIMEOUT_MS = 10_000;

export interface RequestOptions {
    /** Cancels the request (e.g. on unmount). A cancelled request rejects with an `AbortError`, not an `ApiError`. */
    signal?: AbortSignal;
    method?: 'GET' | 'PUT';
    body?: unknown;
    timeoutMs?: number;
}

/** Base URL of the backend. Empty on the web, where the dev server proxies `/api`. */
export interface ApiClient {
    baseUrl: string;
    fetch: typeof fetch;
}

export const defaultClient: ApiClient = {
    baseUrl: '',
    fetch: (input, init) => fetch(input, init),
};

async function errorMessage(response: Response): Promise<string> {
    try {
        const body: unknown = await response.json();
        if (isRecord(body) && typeof body.detail === 'string') return body.detail;
    } catch {
        // Not JSON; fall back to the status.
    }
    return `HTTP ${response.status}`;
}

function abortError(): DOMException {
    return new DOMException('The request was cancelled', 'AbortError');
}

async function readJson(response: Response): Promise<unknown> {
    try {
        return await response.json();
    } catch {
        throw new ApiError('invalidData', 'The response is not JSON', response.status);
    }
}

/**
 * Sends a request and returns the JSON body, checked by `parse`. It fails with an `ApiError` after `timeoutMs`, even
 * if the server never answers, and with an `AbortError` as soon as `signal` is aborted.
 */
export async function fetchJson<T>(
    path: string,
    parse: (body: unknown) => T,
    options: RequestOptions = {},
    client: ApiClient = defaultClient,
): Promise<T> {
    const { signal } = options;
    if (signal?.aborted) throw abortError();

    const controller = new AbortController();
    let timedOut = false;
    let stop: (error: Error) => void = () => {};
    const stopped = new Promise<never>((_, reject) => {
        stop = reject;
    });
    const cancel = () => {
        controller.abort();
        stop(abortError());
    };
    const timer = setTimeout(() => {
        timedOut = true;
        controller.abort();
        stop(new ApiError('timeout', 'The server did not answer in time'));
    }, options.timeoutMs ?? DEFAULT_TIMEOUT_MS);
    signal?.addEventListener('abort', cancel, { once: true });

    const init: RequestInit = { method: options.method ?? 'GET', signal: controller.signal };
    if (options.body !== undefined) {
        init.headers = { 'Content-Type': 'application/json' };
        init.body = JSON.stringify(options.body);
    }

    const request = async (): Promise<T> => {
        let response: Response;
        try {
            response = await client.fetch(`${client.baseUrl}${path}`, init);
        } catch (error) {
            if (timedOut) throw new ApiError('timeout', 'The server did not answer in time');
            if (signal?.aborted) throw abortError();
            throw new ApiError('network', error instanceof Error ? error.message : 'The server could not be reached');
        }
        if (!response.ok) {
            const kind = response.status === 404 ? 'notFound' : 'server';
            throw new ApiError(kind, await errorMessage(response), response.status);
        }
        return parse(await readJson(response));
    };

    try {
        return await Promise.race([request(), stopped]);
    } finally {
        clearTimeout(timer);
        signal?.removeEventListener('abort', cancel);
    }
}

export function isRecord(value: unknown): value is Record<string, unknown> {
    return typeof value === 'object' && value !== null && !Array.isArray(value);
}

/** Checks that `body` is an array and every item passes `isItem`. */
export function arrayOf<T>(isItem: (item: unknown) => item is T, what: string): (body: unknown) => T[] {
    return (body) => {
        if (!Array.isArray(body) || !body.every(isItem)) {
            throw new ApiError('invalidData', `Unexpected ${what} response`);
        }
        return body;
    };
}

export function isNumber(value: unknown): value is number {
    return typeof value === 'number' && Number.isFinite(value);
}

export function isString(value: unknown): value is string {
    return typeof value === 'string';
}

export function isNullable<T>(check: (value: unknown) => value is T): (value: unknown) => value is T | null {
    return (value): value is T | null => value === null || check(value);
}
