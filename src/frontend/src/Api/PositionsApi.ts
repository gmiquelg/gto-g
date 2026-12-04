import { arrayOf, defaultClient, fetchJson, isNumber, isRecord, isString, type ApiClient } from './Http';

export interface Position {
    id: number;
    name: string;
    order: number;
}

function isPosition(value: unknown): value is Position {
    return isRecord(value) && isNumber(value.id) && isString(value.name) && isNumber(value.order);
}

/** The positions of a table in action order: 6-max by default, or 9-max. */
export function getPositions(
    signal?: AbortSignal,
    tableSize = 6,
    client: ApiClient = defaultClient,
): Promise<Position[]> {
    const url = tableSize === 6 ? '/api/positions' : `/api/positions?tableSize=${tableSize}`;
    return fetchJson(url, arrayOf(isPosition, 'positions'), { signal }, client);
}
