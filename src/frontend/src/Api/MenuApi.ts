import { arrayOf, defaultClient, fetchJson, isNullable, isNumber, isRecord, isString, type ApiClient } from './Http';

export interface MenuItem {
    id: number;
    name: string;
    route: string;
    /** Icon key, resolved by the UI (see Components/Icons). */
    icon: string | null;
    order: number;
}

export const MAIN_MENU_CODE = 'MMAIN';

function isMenuItem(value: unknown): value is MenuItem {
    return (
        isRecord(value) &&
        isNumber(value.id) &&
        isString(value.name) &&
        isString(value.route) &&
        isNullable(isString)(value.icon) &&
        isNumber(value.order)
    );
}

export function getMenuItems(
    code: string,
    signal?: AbortSignal,
    client: ApiClient = defaultClient,
): Promise<MenuItem[]> {
    return fetchJson(`/api/menus/${encodeURIComponent(code)}`, arrayOf(isMenuItem, 'menu'), { signal }, client);
}
