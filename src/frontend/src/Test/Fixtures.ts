import type { MenuItem } from '@/Api/MenuApi';
import type { Position } from '@/Api/PositionsApi';
import type { Range, RangeAction } from '@/Api/StudyApi';

export const POSITIONS: Position[] = ['UTG', 'MP', 'CO', 'BTN', 'SB', 'BB'].map((name, index) => ({
    id: index + 1,
    name,
    order: index + 1,
}));

export const MENU: MenuItem[] = [
    { id: 1, name: 'menu.home', route: '/', icon: 'home', order: 1 },
    { id: 2, name: 'menu.trainer', route: '/trainer', icon: 'trainer', order: 2 },
    { id: 3, name: 'menu.study', route: '/study', icon: 'study', order: 3 },
];

export const RANGES: Range[] = [
    { id: 10, heroPositionId: 1, villainPositionId: null, situationType: 'RFI', description: 'UTG open', order: 1 },
    { id: 11, heroPositionId: 1, villainPositionId: 4, situationType: 'VS_3BET', description: 'vs BTN 3bet', order: 2 },
];

export const RANGE_ACTIONS: RangeAction[] = [
    { id: 1, rangeId: 10, handId: 1, action: 'raise', frequency: 100 },
    { id: 2, rangeId: 10, handId: 14, action: 'raise', frequency: 60 },
    { id: 3, rangeId: 10, handId: 14, action: 'call', frequency: 40 },
];
