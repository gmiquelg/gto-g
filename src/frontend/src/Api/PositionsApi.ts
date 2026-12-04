import { arrayOf, defaultClient, fetchJson, isNumber, isRecord, isString, type ApiClient } from './Http';

export interface Position {
    id: number;
    name: string;
    order: number;
}

function isPosition(value: unknown): value is Position {
    return isRecord(value) && isNumber(value.id) && isString(value.name) && isNumber(value.order);
}

export function getPositions(signal?: AbortSignal, client: ApiClient = defaultClient): Promise<Position[]> {
    return fetchJson('/api/positions', arrayOf(isPosition, 'positions'), { signal }, client);
}
