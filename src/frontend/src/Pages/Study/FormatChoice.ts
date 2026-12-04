import type { Format } from '@/Api/FormatsApi';

type GameType = Format['gameType'];

function unique<T>(values: readonly T[]): T[] {
    return [...new Set(values)];
}

export function gameTypes(formats: readonly Format[]): GameType[] {
    return unique(formats.map((format) => format.gameType));
}

export function tableSizes(formats: readonly Format[], gameType: GameType): number[] {
    return unique(formats.filter((format) => format.gameType === gameType).map((format) => format.tableSize));
}

/** The formats of one game and table size, deepest first (the order the backend sends them in). */
export function stackFormats(formats: readonly Format[], gameType: GameType, tableSize: number): Format[] {
    return formats.filter((format) => format.gameType === gameType && format.tableSize === tableSize);
}

/** The format shown when the URL names none: the first one with data. */
export function defaultFormat(formats: readonly Format[]): Format | undefined {
    return formats.find((format) => format.available) ?? formats[0];
}

/**
 * The format to show after changing the game or the table: the same stack depth if it exists there, otherwise the
 * first one with data, otherwise the first one.
 */
export function switchFormat(
    formats: readonly Format[],
    current: Format,
    change: { gameType?: GameType; tableSize?: number },
): Format {
    const gameType = change.gameType ?? current.gameType;
    const sizes = tableSizes(formats, gameType);
    const wanted = change.tableSize ?? current.tableSize;
    const tableSize = sizes.includes(wanted) ? wanted : (sizes[0] ?? wanted);
    const candidates = stackFormats(formats, gameType, tableSize);
    return (
        candidates.find((format) => format.stackBb === current.stackBb) ??
        candidates.find((format) => format.available) ??
        candidates[0] ??
        current
    );
}
