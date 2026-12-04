/** The spot shown by Study, kept in the URL so back, forward, bookmarks and links work. */
export interface StudyLocation {
    /** Format code; null until one is chosen (the first available format is shown). */
    format: string | null;
    /** Spot path; empty for the first spot of the hand. */
    path: string;
}

/**
 * The query string of a spot: `?format=cash-6max-100bb&path=LJ:F+HJ:R2.5`. Steps are joined with `+` (a space in a
 * query string) and a `+` inside a position name (UTG+1) is escaped, so the path reads back unchanged.
 */
export function studySearch({ format, path }: StudyLocation): string {
    const parts: string[] = [];
    if (format) parts.push(`format=${encodeURIComponent(format)}`);
    if (path) {
        const steps = path.split(' ').map((step) => step.replaceAll('%', '%25').replaceAll('+', '%2B'));
        parts.push(`path=${steps.join('+')}`);
    }
    return parts.length === 0 ? '' : `?${parts.join('&')}`;
}

export function readStudySearch(search: string): StudyLocation {
    const params = new URLSearchParams(search);
    return { format: params.get('format') || null, path: (params.get('path') ?? '').trim() };
}
