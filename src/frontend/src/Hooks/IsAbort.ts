/** True for the error thrown when a request is cancelled on unmount. */
export function isAbort(error: unknown): boolean {
    return error instanceof DOMException && error.name === 'AbortError';
}
