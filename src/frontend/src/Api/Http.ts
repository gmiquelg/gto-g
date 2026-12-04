/** HTTP error with the backend's `{"detail": "..."}` message when there is one. */
export class ApiError extends Error {
    readonly status: number;

    constructor(status: number, message: string) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
    }
}

export interface RequestOptions {
    signal?: AbortSignal;
    method?: 'GET' | 'PUT';
    body?: unknown;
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

/** Sends a request and returns the JSON body, checked by `parse`. */
export async function fetchJson<T>(
    path: string,
    parse: (body: unknown) => T,
    options: RequestOptions = {},
    client: ApiClient = defaultClient,
): Promise<T> {
    const init: RequestInit = { method: options.method ?? 'GET', signal: options.signal };
    if (options.body !== undefined) {
        init.headers = { 'Content-Type': 'application/json' };
        init.body = JSON.stringify(options.body);
    }
    const response = await client.fetch(`${client.baseUrl}${path}`, init);
    if (!response.ok) throw new ApiError(response.status, await errorMessage(response));
    return parse(await response.json());
}

export function isRecord(value: unknown): value is Record<string, unknown> {
    return typeof value === 'object' && value !== null && !Array.isArray(value);
}

/** Checks that `body` is an array and every item passes `isItem`. */
export function arrayOf<T>(isItem: (item: unknown) => item is T, what: string): (body: unknown) => T[] {
    return (body) => {
        if (!Array.isArray(body) || !body.every(isItem)) {
            throw new ApiError(0, `Unexpected ${what} response`);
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
