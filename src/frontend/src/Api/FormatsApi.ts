import { HAND_COUNT } from '@/Poker/HandGrid';
import { ACTION_KINDS, type ActionKind } from '@/Poker/SpotPath';
import {
    ApiError,
    arrayOf,
    defaultClient,
    fetchJson,
    isNullable,
    isNumber,
    isRecord,
    isString,
    type ApiClient,
} from './Http';

/** A game type, a table size and a stack depth. `available` is false while it has no spots ("coming soon"). */
export interface Format {
    code: string;
    gameType: 'cash' | 'tournament';
    tableSize: number;
    stackBb: number;
    anteBb: number;
    /** `approximate`: starting charts; `solved`: an accepted solve. */
    source: 'approximate' | 'solved';
    available: boolean;
}

/** One choice of the player to act. `childPath` is null when the spot after it is not in the data. */
export interface SpotChoice {
    kind: ActionKind;
    /** The total the player has put in after the action; null for fold and check. */
    sizeBb: number | null;
    childPath: string | null;
}

export interface Spot {
    format: string;
    path: string;
    actor: string;
    potBb: number;
    toCallBb: number;
    /** How often the solve reaches the spot (0–1), or null when the data has none. */
    reach: number | null;
    choices: SpotChoice[];
    /** 169 rows in hand-ID order, one percentage per choice. */
    strategy: number[][];
}

function isFormat(value: unknown): value is Format {
    return (
        isRecord(value) &&
        isString(value.code) &&
        (value.gameType === 'cash' || value.gameType === 'tournament') &&
        isNumber(value.tableSize) &&
        isNumber(value.stackBb) &&
        isNumber(value.anteBb) &&
        (value.source === 'approximate' || value.source === 'solved') &&
        typeof value.available === 'boolean'
    );
}

function isChoice(value: unknown): value is SpotChoice {
    return (
        isRecord(value) &&
        ACTION_KINDS.includes(value.kind as ActionKind) &&
        isNullable(isNumber)(value.sizeBb) &&
        isNullable(isString)(value.childPath)
    );
}

function parseSpot(body: unknown): Spot {
    if (
        !isRecord(body) ||
        !isString(body.format) ||
        !isString(body.path) ||
        !isString(body.actor) ||
        !isNumber(body.potBb) ||
        !isNumber(body.toCallBb) ||
        !(body.reach === undefined || isNullable(isNumber)(body.reach)) ||
        !Array.isArray(body.actions) ||
        !body.actions.every(isChoice) ||
        !Array.isArray(body.strategy)
    ) {
        throw new ApiError('invalidData', 'Unexpected spot response');
    }
    const choices = body.actions;
    const strategy: unknown[] = body.strategy;
    const rowsMatch = (row: unknown): row is number[] =>
        Array.isArray(row) && row.length === choices.length && row.every(isNumber);
    if (strategy.length !== HAND_COUNT || !strategy.every(rowsMatch)) {
        throw new ApiError('invalidData', 'Unexpected spot strategy');
    }
    return {
        format: body.format,
        path: body.path,
        actor: body.actor,
        potBb: body.potBb,
        toCallBb: body.toCallBb,
        reach: body.reach ?? null,
        choices,
        strategy,
    };
}

export function getFormats(signal?: AbortSignal, client: ApiClient = defaultClient): Promise<Format[]> {
    return fetchJson('/api/formats', arrayOf(isFormat, 'formats'), { signal }, client);
}

/** The spot reached by `path` in the format `code`; the empty path is the first spot of the hand. */
export function getSpot(
    code: string,
    path: string,
    signal?: AbortSignal,
    client: ApiClient = defaultClient,
): Promise<Spot> {
    const url = `/api/formats/${encodeURIComponent(code)}/spot?path=${encodeURIComponent(path)}`;
    return fetchJson(url, parseSpot, { signal }, client);
}
