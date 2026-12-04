import clsx from 'clsx';
import { useRef, useState, type KeyboardEvent } from 'react';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import { useTranslation } from '@/Hooks/usePreferences';
import { GRID_HANDS, GRID_SIZE, handCombos, type GridHand } from '@/Poker/HandGrid';
import { formatNumber } from './Choices';

export interface GridChoice {
    label: string;
    color: string;
}

interface SpotGridProps {
    choices: readonly GridChoice[];
    /** 169 rows in hand-ID order, one percentage per choice. */
    strategy: readonly (readonly number[])[];
    /** The hand whose cell is marked as selected. */
    selectedHand: number | null;
    /** Hovering a cell shows its hand; leaving the grid gives null. */
    onHover: (handId: number | null) => void;
    /** Focusing or clicking a cell selects its hand. */
    onSelect: (handId: number) => void;
}

const GRID_CLASS = 'grid w-full max-w-[45rem] grid-cols-[repeat(13,1fr)] gap-[2px]';
/** Cells this close to an edge get a tooltip aligned to that edge, so it stays inside the grid. */
const EDGE = 2;

interface TooltipProps {
    hand: GridHand;
    cell: HTMLElement;
    choices: readonly GridChoice[];
    frequencies: readonly number[];
}

/** The mix of the hovered hand, above its cell (below it on the top rows), drawn outside the cells so none clips it. */
const CellTooltip = ({ hand, cell, choices, frequencies }: TooltipProps) => {
    const { t, language } = useTranslation();
    const below = hand.row < EDGE;
    let left = cell.offsetLeft + cell.offsetWidth / 2;
    let shift = '-50%';
    if (hand.col < EDGE) {
        left = cell.offsetLeft;
        shift = '0%';
    } else if (hand.col >= GRID_SIZE - EDGE) {
        left = cell.offsetLeft + cell.offsetWidth;
        shift = '-100%';
    }
    const top = below ? cell.offsetTop + cell.offsetHeight + 6 : cell.offsetTop - 6;

    return (
        <div
            aria-hidden
            data-testid="cell-tooltip"
            className="pointer-events-none absolute z-20 min-w-40 rounded-lg border border-line bg-overlay px-3 py-2 text-xs shadow-popover"
            style={{ left, top, transform: `translate(${shift}, ${below ? '0' : '-100%'})` }}
        >
            <div className="mb-1.5 flex items-baseline justify-between gap-3">
                <span className="text-sm font-semibold text-fg-strong">{hand.name}</span>
                <span className="text-fg-muted">{t('study.hand.combos', { combos: handCombos(hand.id) })}</span>
            </div>
            {choices.map((choice, index) =>
                (frequencies[index] ?? 0) > 0 ? (
                    <div key={index} className="flex items-center gap-2 py-0.5">
                        <span className={clsx('size-2.5 shrink-0 rounded-xs', choice.color)} />
                        <span className="flex-1 text-fg">{choice.label}</span>
                        <span className="text-fg-muted tabular-nums">
                            {formatNumber(language, frequencies[index] ?? 0, 1)} %
                        </span>
                    </div>
                ) : null,
            )}
        </div>
    );
};
const ROWS = Array.from({ length: GRID_SIZE }, (_, row) => GRID_HANDS.slice(row * GRID_SIZE, (row + 1) * GRID_SIZE));

/** The cell index after a key press, or null for keys the grid does not handle. */
function moveFrom(index: number, key: string): number | null {
    const row = Math.floor(index / GRID_SIZE);
    const col = index % GRID_SIZE;
    const at = (r: number, c: number) =>
        Math.min(GRID_SIZE - 1, Math.max(0, r)) * GRID_SIZE + Math.min(GRID_SIZE - 1, Math.max(0, c));
    switch (key) {
        case 'ArrowRight':
            return at(row, col + 1);
        case 'ArrowLeft':
            return at(row, col - 1);
        case 'ArrowDown':
            return at(row + 1, col);
        case 'ArrowUp':
            return at(row - 1, col);
        case 'Home':
            return at(row, 0);
        case 'End':
            return at(row, GRID_SIZE - 1);
        default:
            return null;
    }
}

/**
 * The 13×13 hands of a spot, each cell split into its choices, the most aggressive on the left. An ARIA grid: one
 * tab stop, arrow keys, Home and End; each cell is announced with its mix.
 */
const SpotGrid = ({ choices, strategy, selectedHand, onHover, onSelect }: SpotGridProps) => {
    const { t, language } = useTranslation();
    const [active, setActive] = useState(0);
    const [hovered, setHovered] = useState<{ hand: GridHand; cell: HTMLElement } | null>(null);
    const cells = useRef<(HTMLDivElement | null)[]>([]);
    const order = choices.map((_, index) => index).reverse();

    const mixOf = (hand: GridHand) => {
        const row = strategy[hand.id - 1] ?? [];
        const parts = order
            .filter((index) => (row[index] ?? 0) > 0)
            .map((index) =>
                t('study.grid.part', {
                    choice: choices[index]?.label ?? '',
                    frequency: formatNumber(language, row[index] ?? 0, 1),
                }),
            );
        return t('study.grid.cell', { hand: hand.name, mix: parts.join(', ') });
    };

    const handleKey = (event: KeyboardEvent, index: number) => {
        const next = moveFrom(index, event.key);
        if (next === null) return;
        event.preventDefault();
        setActive(next);
        cells.current[next]?.focus();
    };

    return (
        <div className="relative w-full max-w-[45rem]">
            <div
                role="grid"
                aria-label={t('study.grid.label')}
                className={GRID_CLASS}
                onMouseLeave={() => {
                    setHovered(null);
                    onHover(null);
                }}
            >
                {ROWS.map((hands, row) => (
                    <div role="row" key={row} className="contents">
                        {hands.map((hand, col) => {
                            const index = row * GRID_SIZE + col;
                            const frequencies = strategy[hand.id - 1] ?? [];
                            return (
                                <div
                                    key={hand.id}
                                    ref={(element) => {
                                        cells.current[index] = element;
                                    }}
                                    role="gridcell"
                                    tabIndex={index === active ? 0 : -1}
                                    aria-label={mixOf(hand)}
                                    aria-selected={selectedHand === hand.id}
                                    onMouseEnter={(event) => {
                                        setHovered({ hand, cell: event.currentTarget });
                                        onHover(hand.id);
                                    }}
                                    onFocus={() => {
                                        setActive(index);
                                        onSelect(hand.id);
                                    }}
                                    onClick={() => onSelect(hand.id)}
                                    onKeyDown={(event) => handleKey(event, index)}
                                    className={clsx(
                                        'relative flex aspect-square w-full cursor-pointer overflow-hidden rounded-xs bg-field outline-none',
                                        'focus-visible:ring-2 focus-visible:ring-brand',
                                        selectedHand === hand.id && 'ring-2 ring-brand',
                                    )}
                                >
                                    {order.map((choice) => (
                                        <div
                                            key={choice}
                                            data-testid={`segment-${choice}`}
                                            className={clsx('h-full', choices[choice]?.color)}
                                            style={{ width: `${frequencies[choice] ?? 0}%` }}
                                        />
                                    ))}
                                    <span
                                        aria-hidden
                                        className="absolute inset-0 flex items-center justify-center text-[0.55rem] font-medium text-white [text-shadow:0_1px_2px_rgb(0_0_0/0.6)] sm:text-xs md:text-sm"
                                    >
                                        {hand.name}
                                    </span>
                                </div>
                            );
                        })}
                    </div>
                ))}
            </div>
            {hovered && (
                <CellTooltip
                    hand={hovered.hand}
                    cell={hovered.cell}
                    choices={choices}
                    frequencies={strategy[hovered.hand.id - 1] ?? []}
                />
            )}
        </div>
    );
};

/** The grid while its spot loads: the same cells, so nothing moves when it arrives. */
export const SpotGridSkeleton = () => (
    <LoadingArea className={GRID_CLASS}>
        {GRID_HANDS.map((hand) => (
            <Skeleton key={hand.id} className="aspect-square w-full rounded-xs" />
        ))}
    </LoadingArea>
);

export default SpotGrid;
