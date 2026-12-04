import { act, renderHook, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { POSITIONS } from '@/Test/Fixtures';
import { fixedRandom, mockApi } from '@/Test/MockApi';
import { useTrainerSession } from './useTrainerSession';

async function session(random = fixedRandom(0.5)) {
    mockApi({ '/api/positions': POSITIONS });
    const hook = renderHook(() => useTrainerSession(random));
    await waitFor(() => expect(hook.result.current.positionsRequest.status).toBe('ready'));
    return hook;
}

describe('useTrainerSession', () => {
    it('keeps one hero and one villain while selecting', async () => {
        const { result } = await session();
        act(() => result.current.setRole(1, 'hero'));
        act(() => result.current.setRole(2, 'hero'));
        act(() => result.current.setRole(3, 'villain'));
        expect(result.current.roles).toEqual({ 2: 'hero', 3: 'villain' });
        act(() => result.current.clearRole(2));
        expect(result.current.roles).toEqual({ 3: 'villain' });
    });

    it('starts with the selected seats and rotates the hero to the hero seat', async () => {
        const { result } = await session();
        act(() => result.current.setRole(6, 'hero'));
        act(() => result.current.setRole(1, 'villain'));
        act(() => result.current.start());

        expect(result.current.isTraining).toBe(true);
        expect(result.current.roles).toEqual({ 6: 'hero', 1: 'villain' });
        expect(result.current.rotationOffset).toBe(4); // (3 - 5 + 6) % 6
        expect(result.current.hand).toMatchObject({ heroPosition: 'BB', villainPosition: 'UTG', pot: 4.5 });
        expect(result.current.lastVillainAction).toEqual({ position: 'UTG', action: 'raise', size: 3 });
    });

    it('picks random seats when none are selected', async () => {
        // hero index 0, villain draws 0 (same, redrawn) then 0.99 → index 5
        const { result } = await session(fixedRandom(0, 0, 0.99));
        act(() => result.current.start());
        expect(result.current.hand).toMatchObject({ heroPosition: 'UTG', villainPosition: 'BB' });
    });

    it('fills only the missing seat at random', async () => {
        const { result } = await session(fixedRandom(0));
        act(() => result.current.setRole(1, 'hero'));
        act(() => result.current.start());
        expect(result.current.hand?.villainPosition).toBe('MP');
    });

    it('plays an action and stops back to the manual selection', async () => {
        const { result } = await session();
        act(() => result.current.setRole(1, 'hero'));
        act(() => result.current.start());
        act(() => result.current.act('fold'));
        expect(result.current.hand).toMatchObject({ handOver: true, result: 'hero_fold' });

        act(() => result.current.stop());
        expect(result.current).toMatchObject({
            isTraining: false,
            hand: null,
            rotationOffset: 0,
            roles: { 1: 'hero' },
        });
    });

    it('does not start without at least two positions', async () => {
        mockApi({ '/api/positions': [] });
        const { result } = renderHook(() => useTrainerSession());
        await waitFor(() => expect(result.current.positionsRequest.status).toBe('ready'));
        act(() => result.current.start());
        expect(result.current.isTraining).toBe(false);
    });
});
