import type { Action } from '@/Poker/RangeActions';

/** Background class of each action in the grid, legend, tooltip and edit form. */
export const ACTION_BACKGROUNDS: Readonly<Record<Action, string>> = {
    raise: 'bg-action-raise',
    call: 'bg-action-call',
    fold: 'bg-action-fold',
};
