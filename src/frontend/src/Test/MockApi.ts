import { vi } from 'vitest';

export interface MockResponse {
    status?: number;
    body: unknown;
}

/** A route that never answers, to see the loading state. */
export const NEVER: unique symbol = Symbol('never answers');

/** Response body, a function of the request body for PUT routes, or `NEVER`. */
export type Route = ((body: unknown) => MockResponse) | object | string | number | boolean | null | typeof NEVER;

export function jsonResponse(body: unknown, status = 200): Response {
    return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

/**
 * Replaces `fetch` with fixed routes keyed by `"METHOD url"` or just `url` for GET.
 * Unknown routes answer 404 like the backend.
 */
export function mockApi(routes: Record<string, Route>) {
    const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
        const url = String(input);
        const method = init?.method ?? 'GET';
        const route = routes[`${method} ${url}`] ?? (method === 'GET' ? routes[url] : undefined);
        if (route === undefined) return jsonResponse({ detail: 'Resource not found' }, 404);
        if (route === NEVER) return new Promise<Response>(() => {});
        if (typeof route === 'function') {
            const requestBody: unknown = init?.body ? JSON.parse(String(init.body)) : undefined;
            const response = route(requestBody);
            return jsonResponse(response.body, response.status);
        }
        return jsonResponse(route);
    });
    vi.stubGlobal('fetch', fetchMock);
    return fetchMock;
}

/** Replaces `fetch` with one that cannot reach the server. */
export function offlineApi() {
    const fetchMock = vi.fn(async () => {
        throw new TypeError('Failed to fetch');
    });
    vi.stubGlobal('fetch', fetchMock);
    return fetchMock;
}

/** Random source returning `values` in order, then repeating the last one. */
export function fixedRandom(...values: number[]): () => number {
    let index = 0;
    return () => values[Math.min(index++, values.length - 1)] ?? 0;
}
