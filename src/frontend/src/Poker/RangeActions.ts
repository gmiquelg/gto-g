export const ACTIONS = ['raise', 'call', 'fold'] as const;

export type Action = (typeof ACTIONS)[number];

export interface ActionFrequency {
    action: Action;
    frequency: number;
}

export const REQUIRED_TOTAL = 100;

/** Display order of actions inside a cell, tooltip, legend and edit form. */
export function sortByAction<T extends { action: Action }>(items: readonly T[]): T[] {
    return [...items].sort((a, b) => ACTIONS.indexOf(a.action) - ACTIONS.indexOf(b.action));
}

export function totalFrequency(items: readonly { frequency: number }[]): number {
    return items.reduce((sum, item) => sum + item.frequency, 0);
}

export type FrequencyForm = Record<Action, string>;

/** Why a form cannot be saved; the UI turns it into a translated message. */
export type FormError = { kind: 'empty' } | { kind: 'total'; total: number };

export type FormValidation = { ok: true; actions: ActionFrequency[] } | { ok: false; error: FormError };

/** Turns the edit form into the actions to save; empty fields are left out. */
export function validateFrequencyForm(form: FrequencyForm): FormValidation {
    const actions = ACTIONS.filter((action) => form[action] !== '').map((action) => ({
        action,
        frequency: Number(form[action]),
    }));
    if (actions.length === 0) return { ok: false, error: { kind: 'empty' } };
    const total = totalFrequency(actions);
    if (total !== REQUIRED_TOTAL) return { ok: false, error: { kind: 'total', total } };
    return { ok: true, actions };
}

/** Sum of the non-empty form fields, as shown under the form. */
export function formTotal(form: FrequencyForm): number {
    return ACTIONS.filter((action) => form[action] !== '').reduce((sum, action) => sum + Number(form[action]), 0);
}
