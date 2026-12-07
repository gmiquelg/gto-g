import clsx from 'clsx';
import { useState } from 'react';
import type { Format, Spot } from '@/Api/FormatsApi';
import type { Position } from '@/Api/PositionsApi';
import LoadError from '@/Components/LoadError';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import { choiceColors, choiceLabel, formatNumber } from '@/Components/Study/Choices';
import FormatPicker, { FormatPickerSkeleton } from '@/Components/Study/FormatPicker';
import ActionLine, { ActionLineSkeleton } from '@/Components/Study/ActionLine';
import SpotGrid, { SpotGridSkeleton } from '@/Components/Study/SpotGrid';
import SpotPanel, { SpotPanelSkeleton } from '@/Components/Study/SpotPanel';
import { useTranslation } from '@/Hooks/usePreferences';
import type { Request } from '@/Hooks/useRequest';
import { useStudy } from '@/Hooks/useStudy';
import { Page } from '@/Layouts/MainLayout';
import { summarize } from '@/Poker/SpotSummary';
import { defaultFormat } from './FormatChoice';

/** Below this reach the solver barely trains a spot (the solver stores only these spots by default). */
const RARE_REACH = 0.001;
/** The stored reach has 6 decimals: below this the solve never gets to the spot. */
const NEVER_REACH = 0.000001;

const Divider = () => <div className="border-t border-line" />;
const NOTICE_CLASS = 'flex flex-wrap items-center gap-3 text-sm text-fg-muted';

interface SpotViewProps {
    line: readonly Spot[];
    format: Format;
    positions: Request<Position[]>;
    upcoming: Request<Readonly<Record<string, Spot | null>>>;
    /** True while the next spot loads and this one is still shown. */
    pending: boolean;
    onGo: (path: string) => void;
}

/** The action cards, pot, grid and panel of a loaded spot (the last of `line`). */
const SpotView = ({ line, format, positions, upcoming, pending, onGo }: SpotViewProps) => {
    const spot = line.at(-1) as Spot;
    const { t, language } = useTranslation();
    // The tapped or focused hand stays selected; hovering shows another one until the pointer leaves the grid.
    const [selected, setSelected] = useState<number | null>(null);
    const [shown, setShown] = useState<number | null>(null);
    const colors = choiceColors(spot.choices);
    const choices = spot.choices.map((choice, index) => ({
        label: choiceLabel(t, language, choice.kind, choice.sizeBb),
        color: colors[index] ?? '',
        childPath: choice.childPath,
    }));
    const bb = (value: number) => formatNumber(language, value);

    return (
        // While the next spot loads this one stays; it fades a little only if the wait is noticeable.
        <div
            aria-busy={pending}
            className={clsx('flex flex-col gap-4 transition-opacity', pending && 'opacity-60 delay-300')}
        >
            {positions.status === 'ready' && (
                <ActionLine
                    line={line}
                    positions={positions.data.map((position) => position.name)}
                    stackBb={format.stackBb}
                    anteBb={format.anteBb}
                    upcoming={upcoming}
                    onGo={onGo}
                />
            )}
            {positions.status === 'error' && <LoadError error={positions.error} onRetry={positions.retry} />}
            {(positions.status === 'loading' || positions.status === 'idle') && <ActionLineSkeleton />}
            <p className="text-sm text-fg-soft">
                {t('study.pot', { pot: bb(spot.potBb) })} ·{' '}
                {spot.toCallBb > 0
                    ? t('study.toCall', { actor: spot.actor, amount: bb(spot.toCallBb) })
                    : t('study.toAct', { actor: spot.actor })}
            </p>
            {spot.reach !== null && spot.reach < RARE_REACH && (
                <p className="flex items-center gap-2 text-xs text-fg-muted">
                    <span className="shrink-0 rounded-full border border-brand px-2 py-0.5 font-medium text-brand-fg">
                        {t('study.rare')}
                    </span>
                    {spot.reach < NEVER_REACH
                        ? t('study.rareNever')
                        : t('study.rareNote', { share: formatNumber(language, spot.reach * 100, 3) })}
                </p>
            )}
            <div className="flex flex-col gap-6 lg:flex-row lg:items-start">
                <SpotGrid
                    choices={choices}
                    strategy={spot.strategy}
                    selectedHand={selected}
                    onHover={(handId) => setShown(handId ?? selected)}
                    onSelect={(handId) => {
                        setSelected(handId);
                        setShown(handId);
                    }}
                />
                <SpotPanel
                    choices={choices}
                    shares={summarize(spot.strategy, spot.choices.length)}
                    strategy={spot.strategy}
                    handId={shown}
                />
            </div>
        </div>
    );
};

const SpotSkeleton = () => (
    <>
        <ActionLineSkeleton />
        <LoadingArea>
            <Skeleton className="h-5 w-48 rounded-sm" />
        </LoadingArea>
        <div className="flex flex-col gap-6 lg:flex-row lg:items-start">
            <SpotGridSkeleton />
            <SpotPanelSkeleton />
        </div>
    </>
);

const Study = () => {
    const { t } = useTranslation();
    const study = useStudy();
    const { formats, format, line } = study;
    // The last spot shown stays on screen while the next one loads, so choosing an action never blanks the page.
    const [lastLine, setLastLine] = useState<{ key: string; line: Spot[] } | null>(null);
    const lineKey = `${format?.code} ${study.path}`;
    if (line.status === 'ready' && lastLine?.key !== lineKey) setLastLine({ key: lineKey, line: line.data });
    const previous = lastLine && format && lastLine.line.at(-1)?.format === format.code ? lastLine.line : null;
    const shown = format ?? (formats.status === 'ready' ? defaultFormat(formats.data) : undefined);

    const startOver = () => (shown ? study.selectFormat(shown) : undefined);
    let spotArea;
    if (study.unknownFormat || line.error?.kind === 'notFound') {
        spotArea = (
            <div className={NOTICE_CLASS}>
                <span>{t('study.notFound')}</span>
                <button
                    type="button"
                    onClick={startOver}
                    className="rounded-lg border border-line px-3 py-1.5 font-medium text-fg transition-colors hover:border-brand hover:text-brand-fg"
                >
                    {t('study.backToStart')}
                </button>
            </div>
        );
    } else if (format && !format.available) {
        spotArea = <p className={NOTICE_CLASS}>{t('study.comingSoon')}</p>;
    } else if (line.status === 'error') {
        spotArea = <LoadError error={line.error} onRetry={line.retry} />;
    } else if ((line.status === 'ready' || previous) && format) {
        const pending = line.status !== 'ready';
        spotArea = (
            <SpotView
                line={line.status === 'ready' ? line.data : (previous ?? [])}
                pending={pending}
                format={format}
                positions={study.positions}
                upcoming={study.upcoming}
                onGo={study.goTo}
            />
        );
    } else {
        spotArea = <SpotSkeleton />;
    }

    return (
        <Page title={t('study.title')}>
            <div className="flex flex-col gap-4">
                {formats.status === 'error' && <LoadError error={formats.error} onRetry={formats.retry} />}
                {formats.status === 'ready' && shown && (
                    <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
                        <FormatPicker formats={formats.data} current={shown} onSelect={study.selectFormat} />
                        {shown.source === 'approximate' && (
                            <p className="flex items-center gap-2 text-xs text-fg-muted">
                                <span className="rounded-full border border-brand px-2 py-0.5 font-medium text-brand-fg">
                                    {t('study.approximate')}
                                </span>
                                {t('study.approximateNote')}
                            </p>
                        )}
                    </div>
                )}
                {(formats.status === 'loading' || formats.status === 'idle') && <FormatPickerSkeleton />}

                <Divider />
                {spotArea}
            </div>
        </Page>
    );
};

export default Study;
