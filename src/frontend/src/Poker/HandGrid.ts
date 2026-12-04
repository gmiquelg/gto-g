/** Ranks from the top-left of the 13×13 grid (A) to the bottom-right (2). */
export const GRID_RANKS = ['A', 'K', 'Q', 'J', 'T', '9', '8', '7', '6', '5', '4', '3', '2'] as const;

export const GRID_SIZE = GRID_RANKS.length;
export const HAND_COUNT = 169;

export interface GridHand {
    row: number;
    col: number;
    name: string;
    /** 1–13 pairs (AA→22), 14–91 suited (row by row), 92–169 offsuit. Shared with the database. */
    id: number;
}

/** Pairs on the diagonal, suited hands above it, offsuit hands below it. */
export function handName(row: number, col: number): string {
    const rowRank = GRID_RANKS[row];
    const colRank = GRID_RANKS[col];
    if (rowRank === undefined || colRank === undefined) {
        throw new RangeError(`Cell ${row},${col} is outside the grid`);
    }
    if (row === col) return `${rowRank}${colRank}`;
    if (row < col) return `${rowRank}${colRank}s`;
    return `${colRank}${rowRank}o`;
}

function buildHandIds(): number[][] {
    const ids = Array.from({ length: GRID_SIZE }, () => Array<number>(GRID_SIZE).fill(0));
    let id = 1;
    for (let i = 0; i < GRID_SIZE; i++) ids[i]![i] = id++;
    for (let row = 0; row < GRID_SIZE; row++) {
        for (let col = row + 1; col < GRID_SIZE; col++) ids[row]![col] = id++;
    }
    for (let row = 1; row < GRID_SIZE; row++) {
        for (let col = 0; col < row; col++) ids[row]![col] = id++;
    }
    return ids;
}

const HAND_IDS = buildHandIds();

/** All 169 cells in display order (row by row). */
export const GRID_HANDS: readonly GridHand[] = HAND_IDS.flatMap((cols, row) =>
    cols.map((id, col) => ({ row, col, id, name: handName(row, col) })),
);

/** Starting combos of all hands: 13 × 6 + 78 × 4 + 78 × 12. */
export const TOTAL_COMBOS = 1326;

/** Card combinations of a hand: 6 for a pair, 4 suited, 12 offsuit. */
export function handCombos(id: number): number {
    if (id < 1 || id > HAND_COUNT) throw new RangeError(`Hand ${id} does not exist`);
    if (id <= 13) return 6;
    return id <= 91 ? 4 : 12;
}
