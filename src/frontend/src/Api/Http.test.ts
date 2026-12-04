import { describe, expect, it, vi } from 'vitest';
import { jsonResponse } from '@/Test/MockApi';
import { ApiError, arrayOf, fetchJson, isNumber, type ApiClient } from './Http';

function client(response: Response): ApiClient & { fetch: ReturnType<typeof vi.fn> } {
    return { baseUrl: 'http://api', fetch: vi.fn(async () => response) };
}

const numbers = arrayOf(isNumber, 'numbers');

describe('fetchJson', () => {
    it('returns the parsed body', async () => {
        const api = client(jsonResponse([1, 2]));
        await expect(fetchJson('/api/x', numbers, {}, api)).resolves.toEqual([1, 2]);
        expect(api.fetch).toHaveBeenCalledWith('http://api/api/x', { method: 'GET', signal: undefined });
    });

    it('sends a JSON body', async () => {
        const api = client(jsonResponse([]));
        const signal = new AbortController().signal;
        await fetchJson('/api/x', numbers, { method: 'PUT', body: [{ a: 1 }], signal }, api);
        expect(api.fetch).toHaveBeenCalledWith('http://api/api/x', {
            method: 'PUT',
            signal,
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
        expect(error).toMatchObject({ status: 404, message: 'Range 1 not found' });
    });

    it('falls back to the status when the error body is not JSON', async () => {
        const response = new Response('<html>', { status: 502 });
        await expect(fetchJson('/api/x', numbers, {}, client(response))).rejects.toMatchObject({
            status: 502,
            message: 'HTTP 502',
        });
    });

    it('rejects a body with an unexpected shape', async () => {
        await expect(fetchJson('/api/x', numbers, {}, client(jsonResponse([1, 'two'])))).rejects.toThrow(
            'Unexpected numbers response',
        );
        await expect(fetchJson('/api/x', numbers, {}, client(jsonResponse({ items: [] })))).rejects.toThrow(ApiError);
    });
});
