import { afterEach, describe, expect, it, vi } from 'vitest';
import { jsonResponse } from '@/Test/MockApi';
import { ApiError, arrayOf, DEFAULT_TIMEOUT_MS, fetchJson, isNumber, type ApiClient } from './Http';

function client(response: Response): ApiClient & { fetch: ReturnType<typeof vi.fn> } {
    return { baseUrl: 'http://api', fetch: vi.fn(async () => response) };
}

const numbers = arrayOf(isNumber, 'numbers');

describe('fetchJson', () => {
    it('returns the parsed body', async () => {
        const api = client(jsonResponse([1, 2]));
        await expect(fetchJson('/api/x', numbers, {}, api)).resolves.toEqual([1, 2]);
        expect(api.fetch).toHaveBeenCalledWith('http://api/api/x', { method: 'GET', signal: expect.any(AbortSignal) });
    });

    it('sends a JSON body', async () => {
        const api = client(jsonResponse([]));
        await fetchJson('/api/x', numbers, { method: 'PUT', body: [{ a: 1 }] }, api);
        expect(api.fetch).toHaveBeenCalledWith('http://api/api/x', {
            method: 'PUT',
            signal: expect.any(AbortSignal),
            headers: { 'Content-Type': 'application/json' },
            body: '[{"a":1}]',
        });
    });

    it('throws ApiError with the backend detail', async () => {
        const error = await fetchJson(
            '/api/x',
            numbers,
            {},
            client(jsonResponse({ detail: 'Range 1 not found' }, 404)),
        ).catch((caught: unknown) => caught);
        expect(error).toBeInstanceOf(ApiError);
        expect(error).toMatchObject({ kind: 'notFound', status: 404, message: 'Range 1 not found' });
    });

    it('falls back to the status when the error body is not JSON', async () => {
        const response = new Response('<html>', { status: 502 });
        await expect(fetchJson('/api/x', numbers, {}, client(response))).rejects.toMatchObject({
            kind: 'server',
            status: 502,
            message: 'HTTP 502',
        });
    });

    it('rejects a body with an unexpected shape', async () => {
        await expect(fetchJson('/api/x', numbers, {}, client(jsonResponse([1, 'two'])))).rejects.toThrow(
            'Unexpected numbers response',
        );
        await expect(fetchJson('/api/x', numbers, {}, client(jsonResponse({ items: [] })))).rejects.toMatchObject({
            kind: 'invalidData',
        });
        await expect(fetchJson('/api/x', numbers, {}, client(new Response('<html>')))).rejects.toMatchObject({
            kind: 'invalidData',
        });
    });

    it('fails as a network error when the server cannot be reached', async () => {
        const api: ApiClient = {
            baseUrl: '',
            fetch: async () => {
                throw new TypeError('Failed to fetch');
            },
        };
        await expect(fetchJson('/api/x', numbers, {}, api)).rejects.toMatchObject({ kind: 'network' });
    });
});

describe('fetchJson without an answer', () => {
    afterEach(() => {
        vi.useRealTimers();
    });

    /** A server that never answers and ignores the abort signal. */
    const silent: ApiClient = { baseUrl: '', fetch: () => new Promise<Response>(() => {}) };

    it('fails with a timeout after the default time', async () => {
        vi.useFakeTimers();
        const result = fetchJson('/api/x', numbers, {}, silent).catch((caught: unknown) => caught);
        await vi.advanceTimersByTimeAsync(DEFAULT_TIMEOUT_MS - 1);
        await vi.advanceTimersByTimeAsync(1);
        expect(await result).toMatchObject({ kind: 'timeout' });
    });

    it('aborts the request it sent when the time runs out', async () => {
        vi.useFakeTimers();
        const fetchMock = vi.fn<typeof fetch>(() => new Promise<Response>(() => {}));
        const result = fetchJson('/api/x', numbers, { timeoutMs: 50 }, { baseUrl: '', fetch: fetchMock }).catch(
            (caught: unknown) => caught,
        );
        await vi.advanceTimersByTimeAsync(50);
        await result;
        expect(fetchMock.mock.calls[0]![1]!.signal!.aborted).toBe(true);
    });

    it('rejects with an AbortError, not an ApiError, when the caller cancels', async () => {
        const controller = new AbortController();
        const result = fetchJson('/api/x', numbers, { signal: controller.signal }, silent).catch(
            (caught: unknown) => caught,
        );
        controller.abort();
        expect(await result).toMatchObject({ name: 'AbortError' });
        await expect(fetchJson('/api/x', numbers, { signal: controller.signal }, silent)).rejects.toMatchObject({
            name: 'AbortError',
        });
    });
});
