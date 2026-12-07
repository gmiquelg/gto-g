import type { Format, Spot } from '@/Api/FormatsApi';
import type { MenuItem } from '@/Api/MenuApi';
import type { Position } from '@/Api/PositionsApi';

export const POSITIONS: Position[] = ['LJ', 'HJ', 'CO', 'BTN', 'SB', 'BB'].map((name, index) => ({
    id: index + 1,
    name,
    order: index + 1,
}));

export const MENU: MenuItem[] = [
    { id: 1, name: 'menu.home', route: '/', icon: 'home', order: 1 },
    { id: 2, name: 'menu.trainer', route: '/trainer', icon: 'trainer', order: 2 },
    { id: 3, name: 'menu.study', route: '/study', icon: 'study', order: 3 },
];

export const CASH = 'cash-6max-100bb';

export const FORMATS: Format[] = [
    { code: CASH, gameType: 'cash', tableSize: 6, stackBb: 100, anteBb: 0, source: 'approximate', available: true },
    ...[6, 9].flatMap((tableSize) =>
        [100, 20].map((stackBb): Format => ({
            code: `mtt-${tableSize}max-${stackBb}bb`,
            gameType: 'tournament',
            tableSize,
            stackBb,
            anteBb: 1,
            source: 'approximate',
            available: false,
        })),
    ),
];

/** 169 strategy rows: every hand takes the first choice, except the rows given by hand ID. */
export function strategyOf(choiceCount: number, rows: Readonly<Record<number, number[]>> = {}): number[][] {
    return Array.from(
        { length: 169 },
        (_, index) => rows[index + 1] ?? Array.from({ length: choiceCount }, (_, choice) => (choice === 0 ? 100 : 0)),
    );
}

/** LJ first in: AA always raises, AKs raises 60 % (hand IDs 1 and 14). */
export const ROOT_SPOT: Spot = {
    format: CASH,
    path: '',
    actor: 'LJ',
    potBb: 1.5,
    toCallBb: 1,
    reach: 1,
    choices: [
        { kind: 'fold', sizeBb: null, childPath: 'LJ:F' },
        { kind: 'raise', sizeBb: 2.5, childPath: 'LJ:R2.5' },
    ],
    strategy: strategyOf(2, { 1: [0, 100], 14: [40, 60] }),
};

/** HJ facing the LJ open: only the 3-bet has a spot after it. */
export const VS_OPEN_SPOT: Spot = {
    format: CASH,
    path: 'LJ:R2.5',
    actor: 'HJ',
    potBb: 4,
    toCallBb: 2.5,
    reach: 0.228,
    choices: [
        { kind: 'fold', sizeBb: null, childPath: null },
        { kind: 'call', sizeBb: 2.5, childPath: null },
        { kind: 'raise', sizeBb: 7.5, childPath: 'LJ:R2.5 HJ:R7.5' },
        { kind: 'allin', sizeBb: 100, childPath: null },
    ],
    strategy: strategyOf(4, { 1: [0, 0, 80, 20], 14: [0, 50, 50, 0] }),
};

/** The URL of a spot, as the frontend requests it. */
export function spotUrl(path: string, code = CASH): string {
    return `/api/formats/${code}/spot?path=${encodeURIComponent(path)}`;
}

/** A spot as the backend sends it: the choices are called `actions` there. */
export function spotBody({ choices, ...spot }: Spot) {
    return { ...spot, actions: choices };
}
