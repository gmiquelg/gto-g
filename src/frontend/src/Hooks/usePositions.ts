import { getPositions, type Position } from '@/Api/PositionsApi';
import { useRequest, type Request } from './useRequest';

/** Table positions in action order, for a 6-max table unless told otherwise; `null` loads nothing yet. */
export function usePositions(tableSize: number | null = 6): Request<Position[]> {
    return useRequest(tableSize, (size, signal) => getPositions(signal, size));
}
