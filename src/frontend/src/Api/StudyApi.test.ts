import { describe, expect, it } from 'vitest';
import { RANGE_ACTIONS, RANGES } from '@/Test/Fixtures';
import { mockApi } from '@/Test/MockApi';
import { getRangeActions, getRanges, saveHandActions } from './StudyApi';

describe('StudyApi', () => {
    it('loads ranges of a hero position', async () => {
        mockApi({ '/api/study/ranges?heroPositionId=1': RANGES });
        await expect(getRanges(1)).resolves.toEqual(RANGES);
    });

    it('loads range actions', async () => {
        mockApi({ '/api/study/ranges/10/actions': RANGE_ACTIONS });
        await expect(getRangeActions(10)).resolves.toEqual(RANGE_ACTIONS);
    });

    it('rejects unknown actions in a response', async () => {
        mockApi({ '/api/study/ranges/10/actions': [{ ...RANGE_ACTIONS[0], action: 'RAISE' }] });
        await expect(getRangeActions(10)).rejects.toThrow('Unexpected range actions response');
    });

    it('saves the actions of one hand', async () => {
        const fetchMock = mockApi({
            'PUT /api/study/ranges/10/hands/14/actions': (body) => ({
                body: (body as { action: string; frequency: number }[]).map((item, index) => ({
                    id: index + 1,
                    rangeId: 10,
                    handId: 14,
                    ...item,
                })),
            }),
        });
        const saved = await saveHandActions(10, 14, [{ action: 'call', frequency: 100 }]);
        expect(saved).toEqual([{ id: 1, rangeId: 10, handId: 14, action: 'call', frequency: 100 }]);
        expect(fetchMock.mock.calls[0]?.[1]?.body).toBe('[{"action":"call","frequency":100}]');
    });
});
