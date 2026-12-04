/** Router state passed to /login: the page to return to after logging in, or a notice to show. */
export type LoginNotice = 'passwordReset' | 'accountCreated';

export interface LoginState {
    from?: string;
    notice?: LoginNotice;
}

export function loginState(state: unknown): LoginState {
    if (typeof state !== 'object' || state === null) return {};
    const { from, notice } = state as Record<string, unknown>;
    return {
        from: typeof from === 'string' && from.startsWith('/') ? from : undefined,
        notice: notice === 'passwordReset' || notice === 'accountCreated' ? notice : undefined,
    };
}
