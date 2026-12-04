import { useCallback, useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { getFormats, getSpot, type Format, type Spot } from '@/Api/FormatsApi';
import { ApiError } from '@/Api/Http';
import type { Position } from '@/Api/PositionsApi';
import { defaultFormat } from '@/Pages/Study/FormatChoice';
import { upcomingPlayers, type UpcomingPlayer } from '@/Poker/SpotLine';
import { parsePath } from '@/Poker/SpotPath';
import { readStudySearch, studySearch } from '@/Pages/Study/StudyUrl';
import { usePositions } from './usePositions';
import { useRequest, type Request } from './useRequest';

export interface Study {
    formats: Request<Format[]>;
    /** The format shown; undefined until the formats load, or when the URL names one that does not exist. */
    format: Format | undefined;
    /** True once the formats show that the URL's format does not exist. */
    unknownFormat: boolean;
    path: string;
    /**
     * Every spot of the path, from the first spot of the hand to the one shown (the last); `idle` for a format without
     * data yet.
     */
    line: Request<Spot[]>;
    /** Positions of the format's table, in action order. */
    positions: Request<Position[]>;
    /**
     * The default options of each player still to act: the spot reached when everyone before them folds, or null
     * when it is not in the data. Loads once the line and the positions are in.
     */
    upcoming: Request<Readonly<Record<string, Spot | null>>>;
    /** Opens the spot at `path` in the current format, as a new browser history entry. */
    goTo: (path: string) => void;
    /** Opens the first spot of `format`. */
    selectFormat: (format: Format) => void;
}

const FORMATS_KEY = 'formats';

/** Study page state. The format and spot come from the URL, so back and forward move through visited spots. */
export function useStudy(): Study {
    const location = useLocation();
    const navigate = useNavigate();
    const { format: formatInUrl, path } = readStudySearch(location.search);

    const formats = useRequest(FORMATS_KEY, (_key, signal) => getFormats(signal));
    const list = formats.status === 'ready' ? formats.data : undefined;
    const format = list && (formatInUrl ? list.find((item) => item.code === formatInUrl) : defaultFormat(list));
    const unknownFormat = list !== undefined && format === undefined;
    // With a format in the URL the spot loads alongside the formats; without one it waits for the default.
    const code = formatInUrl ?? format?.code ?? null;
    const comingSoon = format !== undefined && !format.available;
    const spotKey = code === null || comingSoon || unknownFormat ? null : `${code} ${path}`;

    // Spots never change while the page is open: each is loaded once, and the spots a click can open next are loaded
    // ahead, so choosing an action shows the next spot at once instead of a loading state.
    const [cache] = useState(() => new SpotCache());
    const line = useRequest(
        spotKey,
        (_key, signal) => loadLine(cache, code ?? '', path, signal),
        () => cache.peekLine(code ?? '', path),
    );
    const positions = usePositions(format?.tableSize ?? null);
    const names = positions.status === 'ready' ? positions.data.map((position) => position.name) : null;
    const actor = line.status === 'ready' ? line.data.at(-1)?.actor : undefined;
    const upcomingKey = spotKey && names && actor ? `${spotKey} ${names.join(',')}` : null;
    const later = upcomingPlayers(names ?? [], path, actor ?? '');
    const upcoming = useRequest(
        upcomingKey,
        (_key, signal) => loadUpcoming(cache, code ?? '', later, signal),
        () => cache.peekUpcoming(code ?? '', later),
    );
    const shownSpot = line.status === 'ready' ? line.data.at(-1) : undefined;
    const laterSpots = upcoming.status === 'ready' ? upcoming.data : undefined;
    useEffect(() => {
        if (code === null) return;
        cache.prefetchChildren(code, shownSpot);
        Object.values(laterSpots ?? {}).forEach((spot) => cache.prefetchChildren(code, spot));
    }, [cache, code, shownSpot, laterSpots]);

    const goTo = useCallback(
        (next: string) => void navigate({ search: studySearch({ format: code, path: next }) }),
        [navigate, code],
    );
    const selectFormat = useCallback(
        (next: Format) => void navigate({ search: studySearch({ format: next.code, path: '' }) }),
        [navigate],
    );

    return { formats, format, unknownFormat, path, line, positions, upcoming, goTo, selectFormat };
}

/** Spots by format and path, kept for the page's life. A spot that is not in the data is kept as null. */
class SpotCache {
    private readonly pending = new Map<string, Promise<Spot | null>>();
    private readonly loaded = new Map<string, Spot | null>();

    /** The spot, null when it is not in the data, or undefined when it has not loaded yet. */
    peek(code: string, path: string): Spot | null | undefined {
        return this.loaded.get(`${code} ${path}`);
    }

    /** Loads a spot once; "not found" gives null. Other failures are not kept, so Retry loads it again. */
    load(code: string, path: string): Promise<Spot | null> {
        const key = `${code} ${path}`;
        let spot = this.pending.get(key);
        if (!spot) {
            spot = getSpot(code, path).then(
                (loaded): Spot | null => loaded,
                (error: unknown) => {
                    if (error instanceof ApiError && error.kind === 'notFound') return null;
                    throw error;
                },
            );
            this.pending.set(key, spot);
            spot.then(
                (loaded) => this.loaded.set(key, loaded),
                () => this.pending.delete(key),
            );
        }
        return spot;
    }

    /** Every spot of a path when all are loaded and exist; otherwise undefined. */
    peekLine(code: string, path: string): Spot[] | undefined {
        const paths = linePaths(path);
        const spots = paths?.map((spotPath) => this.peek(code, spotPath));
        return spots?.every((spot) => spot) ? (spots as Spot[]) : undefined;
    }

    peekUpcoming(code: string, players: readonly UpcomingPlayer[]): Record<string, Spot | null> | undefined {
        const spots = players.map(({ path }) => (path === null ? null : this.peek(code, path)));
        if (spots.some((spot) => spot === undefined)) return undefined;
        return Object.fromEntries(players.map(({ position }, index) => [position, spots[index] ?? null]));
    }

    /** Loads in the background the spots that the choices of `spot` open. */
    prefetchChildren(code: string, spot: Spot | null | undefined) {
        spot?.choices.forEach(({ childPath }) => {
            if (childPath !== null) this.load(code, childPath).catch(() => undefined);
        });
    }
}

function linePaths(path: string): string[] | undefined {
    try {
        return ['', ...parsePath(path).map((step) => step.path)];
    } catch {
        return undefined;
    }
}

/** The spots of `path` and of each path before it. A spot missing from the data is a "not found" error. */
async function loadLine(cache: SpotCache, code: string, path: string, signal: AbortSignal): Promise<Spot[]> {
    const paths = linePaths(path);
    if (!paths) throw new ApiError('notFound', `Invalid path: ${path}`, 404);
    const spots = await Promise.all(paths.map((spotPath) => abortable(cache.load(code, spotPath), signal)));
    if (spots.some((spot) => spot === null)) throw new ApiError('notFound', `Spot '${path}' not found`, 404);
    return spots as Spot[];
}

/** The spots of the players still to act; a spot that is not in the data gives null. */
async function loadUpcoming(
    cache: SpotCache,
    code: string,
    players: readonly UpcomingPlayer[],
    signal: AbortSignal,
): Promise<Record<string, Spot | null>> {
    const spots = await Promise.all(
        players.map(({ path }) => (path === null ? null : abortable(cache.load(code, path), signal))),
    );
    return Object.fromEntries(players.map(({ position }, index) => [position, spots[index] ?? null]));
}

function abortable<T>(promise: Promise<T>, signal: AbortSignal): Promise<T> {
    return new Promise((resolve, reject) => {
        const abort = () => reject(new DOMException('The request was cancelled', 'AbortError'));
        if (signal.aborted) abort();
        signal.addEventListener('abort', abort, { once: true });
        promise.then(resolve, reject).finally(() => signal.removeEventListener('abort', abort));
    });
}
