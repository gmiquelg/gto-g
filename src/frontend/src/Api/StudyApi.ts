import { ACTIONS, type Action, type ActionFrequency } from '@/Poker/RangeActions';
import { arrayOf, defaultClient, fetchJson, isNullable, isNumber, isRecord, isString, type ApiClient } from './Http';

export interface Range {
    id: number;
    heroPositionId: number;
    villainPositionId: number | null;
    situationType: string;
    description: string | null;
    order: number;
}

export interface RangeAction extends ActionFrequency {
    id: number;
    rangeId: number;
    handId: number;
}

function isRange(value: unknown): value is Range {
    return (
        isRecord(value) &&
        isNumber(value.id) &&
        isNumber(value.heroPositionId) &&
        isNullable(isNumber)(value.villainPositionId) &&
        isString(value.situationType) &&
        isNullable(isString)(value.description) &&
        isNumber(value.order)
    );
}

function isAction(value: unknown): value is Action {
    return ACTIONS.includes(value as Action);
}

function isRangeAction(value: unknown): value is RangeAction {
    return (
        isRecord(value) &&
        isNumber(value.id) &&
        isNumber(value.rangeId) &&
        isNumber(value.handId) &&
        isAction(value.action) &&
        isNumber(value.frequency)
    );
}

const parseRangeActions = arrayOf(isRangeAction, 'range actions');

export function getRanges(
    heroPositionId: number,
    signal?: AbortSignal,
    client: ApiClient = defaultClient,
): Promise<Range[]> {
    return fetchJson(
        `/api/study/ranges?heroPositionId=${heroPositionId}`,
        arrayOf(isRange, 'ranges'),
        { signal },
        client,
    );
}

export function getRangeActions(
    rangeId: number,
    signal?: AbortSignal,
    client: ApiClient = defaultClient,
): Promise<RangeAction[]> {
    return fetchJson(`/api/study/ranges/${rangeId}/actions`, parseRangeActions, { signal }, client);
}

/** Replaces every action of one hand in one range; returns the saved rows. */
export function saveHandActions(
    rangeId: number,
    handId: number,
    actions: readonly ActionFrequency[],
    client: ApiClient = defaultClient,
): Promise<RangeAction[]> {
    return fetchJson(
        `/api/study/ranges/${rangeId}/hands/${handId}/actions`,
        parseRangeActions,
        { method: 'PUT', body: actions },
        client,
    );
}
