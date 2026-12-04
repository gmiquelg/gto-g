import { getPositions, type Position } from '@/Api/PositionsApi';
import { useRequest, type Request } from './useRequest';

const POSITIONS_KEY = 'positions';

/** Table positions in display order. */
export function usePositions(): Request<Position[]> {
    return useRequest(POSITIONS_KEY, (_key, signal) => getPositions(signal));
}
