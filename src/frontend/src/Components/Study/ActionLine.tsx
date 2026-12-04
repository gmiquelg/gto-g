import clsx from 'clsx';
import { useEffect, useRef } from 'react';
import type { Spot } from '@/Api/FormatsApi';
import LoadError from '@/Components/LoadError';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import { useTranslation } from '@/Hooks/usePreferences';
import type { Request } from '@/Hooks/useRequest';
import { lineStacks, upcomingPlayers } from '@/Poker/SpotLine';
import { parsePath, type PathStep } from '@/Poker/SpotPath';
import { choiceLabel, formatNumber } from './Choices';

interface ActionLineProps {
    /** The spots of the path, the shown one last. */
    line: readonly Spot[];
    /** The table's positions in action order. */
    positions: readonly string[];
    stackBb: number;
    anteBb: number;
    /** The default options of the players still to act (see `useStudy`). */
    upcoming: Request<Readonly<Record<string, Spot | null>>>;
    onGo: (path: string) => void;
}

/** Room for four choices, so the row keeps its height from spot to spot and while loading. */
const CARD_CLASS = 'flex min-h-[9.25rem] w-32 shrink-0 flex-col rounded-lg border p-2.5 text-left text-sm';
/** Every option of every card: bold and in the brand colour on hover. */
const CHOICE_CLASS =
    'rounded-sm py-0.5 text-left transition-colors enabled:hover:font-bold enabled:hover:text-brand-fg disabled:cursor-not-allowed';

interface CardHeaderProps {
    position: string;
    stack: string;
    active?: boolean;
}

const CardHeader = ({ position, stack, active }: CardHeaderProps) => (
    <span className="mb-1.5 flex items-baseline justify-between gap-2 text-xs font-semibold">
        <span className={active ? 'text-brand-fg' : 'text-fg-soft'}>{position}</span>
        <span className={active ? 'text-brand-fg' : 'text-fg-muted'}>{stack}</span>
    </span>
);

/**
 * The hand as a row of position cards: each player who acted, with the choice taken; the player to act, whose
 * choices open the next spots; and the players still to act with their default options. Choosing one of those folds
 * every player before them.
 */
const ActionLine = ({ line, positions, stackBb, anteBb, upcoming, onGo }: ActionLineProps) => {
    const { t, language } = useTranslation();
    const current = useRef<HTMLDivElement>(null);
    const spot = line.at(-1);
    const steps: PathStep[] = spot ? parsePath(spot.path) : [];
    const stacks = lineStacks(positions, stackBb, anteBb, steps);
    const bb = (value: number) => formatNumber(language, value);

    useEffect(() => {
        current.current?.scrollIntoView?.({ block: 'nearest', inline: 'nearest' });
    }, [spot?.path]);

    if (!spot) return null;
    const label = (choice: Spot['choices'][number]) => choiceLabel(t, language, choice.kind, choice.sizeBb);

    const later = upcomingPlayers(positions, spot.path, spot.actor);

    return (
        <nav aria-label={t('study.line.label')} className="-mx-1 overflow-x-auto px-1 pt-1 pb-2">
            <ol className="flex gap-2">
                {steps.map((step, index) => {
                    const acted = line[index];
                    if (!acted) return null;
                    return (
                        <li key={step.path}>
                            <div className={clsx(CARD_CLASS, 'border-line bg-panel')}>
                                <button
                                    type="button"
                                    onClick={() => onGo(acted.path)}
                                    aria-label={t('study.line.backTo', { position: step.position })}
                                    className="rounded-sm text-left transition-colors hover:text-fg-strong"
                                >
                                    <CardHeader
                                        position={step.position}
                                        stack={bb(stacks.beforeStep[index] ?? stackBb)}
                                    />
                                </button>
                                {acted.choices.map((choice, choiceIndex) => {
                                    const taken =
                                        choice.kind === step.kind &&
                                        (step.raiseTo === null || step.raiseTo === choice.sizeBb);
                                    return (
                                        <button
                                            key={choiceIndex}
                                            type="button"
                                            aria-current={taken ? 'step' : undefined}
                                            disabled={choice.childPath === null}
                                            title={choice.childPath === null ? t('study.choices.noData') : undefined}
                                            onClick={() => choice.childPath && onGo(choice.childPath)}
                                            className={clsx(
                                                CHOICE_CLASS,
                                                taken
                                                    ? 'font-semibold text-fg-strong'
                                                    : 'text-fg-subtle disabled:opacity-60',
                                            )}
                                        >
                                            {label(choice)}
                                        </button>
                                    );
                                })}
                            </div>
                        </li>
                    );
                })}

                <li>
                    <div
                        ref={current}
                        role="group"
                        aria-label={t('study.choices.label', { actor: spot.actor })}
                        className={clsx(CARD_CLASS, 'border-brand bg-raised shadow-glow-brand')}
                    >
                        <CardHeader position={spot.actor} stack={bb(stacks.now[spot.actor] ?? stackBb)} active />
                        {spot.choices.map((choice, index) => (
                            <button
                                key={index}
                                type="button"
                                disabled={choice.childPath === null}
                                title={choice.childPath === null ? t('study.choices.noData') : undefined}
                                onClick={() => choice.childPath && onGo(choice.childPath)}
                                className={clsx(CHOICE_CLASS, 'font-medium text-fg-strong disabled:opacity-45')}
                            >
                                {label(choice)}
                            </button>
                        ))}
                    </div>
                </li>

                {later.map(({ position, path }) => {
                    const defaults = upcoming.status === 'ready' ? upcoming.data[position] : null;
                    const header = <CardHeader position={position} stack={bb(stacks.now[position] ?? stackBb)} />;
                    return (
                        <li key={position}>
                            <div className={clsx(CARD_CLASS, 'border-line-subtle bg-panel')}>
                                {path === null ? (
                                    header
                                ) : (
                                    <button
                                        type="button"
                                        onClick={() => onGo(path)}
                                        aria-label={t('study.line.foldTo', { position })}
                                        className="rounded-sm text-left"
                                    >
                                        {header}
                                    </button>
                                )}
                                {defaults?.choices.map((choice, index) => (
                                    <button
                                        key={index}
                                        type="button"
                                        disabled={choice.childPath === null}
                                        title={
                                            choice.childPath === null
                                                ? t('study.choices.noData')
                                                : t('study.line.foldsBefore', { position })
                                        }
                                        onClick={() => choice.childPath && onGo(choice.childPath)}
                                        className={clsx(CHOICE_CLASS, 'text-fg-subtle disabled:opacity-60')}
                                    >
                                        {label(choice)}
                                    </button>
                                ))}
                                {(upcoming.status === 'loading' || upcoming.status === 'idle') && path !== null && (
                                    <span aria-hidden className="mt-1 flex flex-col gap-2">
                                        <Skeleton className="h-3.5 w-12 rounded-sm" />
                                        <Skeleton className="h-3.5 w-16 rounded-sm" />
                                    </span>
                                )}
                            </div>
                        </li>
                    );
                })}
            </ol>
            {upcoming.status === 'error' && (
                <LoadError error={upcoming.error} onRetry={upcoming.retry} className="mt-2" />
            )}
        </nav>
    );
};

/** The row of cards while the spot loads. */
export const ActionLineSkeleton = () => (
    <LoadingArea className="flex gap-2 overflow-hidden pt-1 pb-2">
        {Array.from({ length: 6 }, (_, index) => (
            <Skeleton key={index} className="h-[9.25rem] w-32 shrink-0 rounded-lg" />
        ))}
    </LoadingArea>
);

export default ActionLine;
