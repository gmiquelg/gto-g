import { useEffect, useState } from 'react';
import { getPositions, type Position } from '@/Api/PositionsApi';
import { isAbort } from './IsAbort';

export interface PositionsState {
    positions: Position[];
    loading: boolean;
}

/** Table positions in display order. Empty on error. */
export function usePositions(): PositionsState {
    const [state, setState] = useState<PositionsState>({ positions: [], loading: true });

    useEffect(() => {
        const controller = new AbortController();
        getPositions(controller.signal)
            .then((positions) => setState({ positions, loading: false }))
            .catch((error: unknown) => {
                if (isAbort(error)) return;
                console.error('Failed to fetch positions', error);
                setState({ positions: [], loading: false });
            });
        return () => controller.abort();
    }, []);

    return state;
}
