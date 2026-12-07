import { describe, expect, it } from 'vitest';
import { FORMATS, ROOT_SPOT, spotBody, spotUrl } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import { getFormats, getSpot } from './FormatsApi';

describe('FormatsApi', () => {
    it('loads the formats and a spot', async () => {
        mockApi({ '/api/formats': FORMATS, [spotUrl('')]: spotBody(ROOT_SPOT) });
        await expect(getFormats()).resolves.toEqual(FORMATS);
        await expect(getSpot('cash-6max-100bb', '')).resolves.toEqual(ROOT_SPOT);
    });

    it('escapes the path in the URL', async () => {
        const fetchMock = mockApi({});
        await expect(getSpot('mtt-9max-20bb', 'UTG:F UTG+1:R2')).rejects.toMatchObject({ kind: 'notFound' });
        expect(fetchMock).toHaveBeenCalledWith('/api/formats/mtt-9max-20bb/spot?path=UTG%3AF%20UTG%2B1%3AR2', {
            method: 'GET',
            signal: expect.any(AbortSignal),
        });
    });

    it("reads the spot's reach, and none when the data has none", async () => {
        mockApi({ [spotUrl('')]: { ...spotBody(ROOT_SPOT), reach: null } });
        await expect(getSpot('cash-6max-100bb', '')).resolves.toMatchObject({ reach: null });

        const withoutReach: Record<string, unknown> = { ...spotBody(ROOT_SPOT) };
        delete withoutReach.reach;
        mockApi({ [spotUrl('')]: withoutReach });
        await expect(getSpot('cash-6max-100bb', '')).resolves.toMatchObject({ reach: null });

        mockApi({ [spotUrl('')]: { ...spotBody(ROOT_SPOT), reach: 'often' } });
        await expect(getSpot('cash-6max-100bb', '')).rejects.toMatchObject({ kind: 'invalidData' });
    });

    it('rejects a spot whose strategy does not match its choices', async () => {
        const body = spotBody({ ...ROOT_SPOT, strategy: ROOT_SPOT.strategy.slice(1) });
        mockApi({ [spotUrl('')]: body });
        await expect(getSpot('cash-6max-100bb', '')).rejects.toMatchObject({ kind: 'invalidData' });

        mockApi({ [spotUrl('')]: { ...spotBody(ROOT_SPOT), actions: [{ kind: 'bet', sizeBb: 1, childPath: null }] } });
        await expect(getSpot('cash-6max-100bb', '')).rejects.toMatchObject({ kind: 'invalidData' });
    });
});
