import clsx from 'clsx';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import { useTranslation } from '@/Hooks/usePreferences';
import { SUIT_ICONS } from '@/Components/Icons';
import { handCombos as comboCards, type Card, type Suit } from '@/Poker/Cards';
import { GRID_HANDS, handCombos } from '@/Poker/HandGrid';
import type { ChoiceShare } from '@/Poker/SpotSummary';
import { formatNumber } from './Choices';
import type { GridChoice } from './SpotGrid';

const HEADING_CLASS = 'mb-2 text-xs font-medium text-fg-subtle uppercase';
const Swatch = ({ color }: { color: string }) => (
    <span aria-hidden className={clsx('size-3 shrink-0 rounded-xs', color)} />
);

const SUIT_BACKGROUNDS: Readonly<Record<Suit, string>> = {
    s: 'bg-suit-spade',
    h: 'bg-suit-heart',
    d: 'bg-suit-diamond',
    c: 'bg-suit-club',
};

const MiniCard = ({ card }: { card: Card }) => {
    const SuitIcon = SUIT_ICONS[card.suit];
    return (
        <span
            className={clsx(
                'flex h-7 w-5 flex-col items-center justify-center rounded-[0.2rem] text-[0.7rem] leading-none font-semibold text-white',
                SUIT_BACKGROUNDS[card.suit],
            )}
        >
            {card.value}
            <SuitIcon aria-hidden className="mt-0.5 size-2 fill-current" />
        </span>
    );
};

const SUIT_NAMES: Readonly<Record<Suit, string>> = { s: '♠', h: '♥', d: '♦', c: '♣' };

/** One card combination of the hand, with the hand's mix as a bar under it. */
const ComboTile = ({
    cards,
    choices,
    frequencies,
}: {
    cards: [Card, Card];
    choices: readonly GridChoice[];
    frequencies: readonly number[];
}) => (
    <li
        aria-label={cards.map((card) => card.value + SUIT_NAMES[card.suit]).join('')}
        className="flex flex-col items-center gap-1 rounded-md border border-line bg-panel p-1.5"
    >
        <span className="flex gap-0.5">
            <MiniCard card={cards[0]} />
            <MiniCard card={cards[1]} />
        </span>
        <span aria-hidden className="flex h-1.5 w-full overflow-hidden rounded-full bg-field">
            {choices
                .map((choice, index) => ({ choice, index }))
                .reverse()
                .map(({ choice, index }) => (
                    <span key={index} className={choice.color} style={{ width: `${frequencies[index] ?? 0}%` }} />
                ))}
        </span>
    </li>
);

interface SpotPanelProps {
    choices: readonly GridChoice[];
    shares: readonly ChoiceShare[];
    strategy: readonly (readonly number[])[];
    /** The hand to detail, or null for the hint. */
    handId: number | null;
}

/** Beside the grid (below it on mobile): how often each choice is taken overall, and the mix of one hand. */
const SpotPanel = ({ choices, shares, strategy, handId }: SpotPanelProps) => {
    const { t, language } = useTranslation();
    const hand = handId === null ? undefined : GRID_HANDS.find((item) => item.id === handId);
    const row = hand ? (strategy[hand.id - 1] ?? []) : [];

    return (
        <div className="flex w-full flex-col gap-6 lg:w-72 lg:shrink-0">
            <section aria-labelledby="spot-summary">
                <h2 id="spot-summary" className={HEADING_CLASS}>
                    {t('study.summary.title')}
                </h2>
                <ul className="flex flex-col gap-1.5 text-sm">
                    {choices.map((choice, index) => (
                        <li key={index} className="flex items-center gap-2">
                            <Swatch color={choice.color} />
                            <span className="flex-1 text-fg">{choice.label}</span>
                            <span className="text-fg-muted tabular-nums">
                                {t('study.summary.line', {
                                    share: formatNumber(language, shares[index]?.share ?? 0, 1),
                                    combos: formatNumber(language, shares[index]?.combos ?? 0, 1),
                                })}
                            </span>
                        </li>
                    ))}
                </ul>
            </section>

            <section aria-labelledby="hand-details" className="min-h-40">
                <h2 id="hand-details" className={HEADING_CLASS}>
                    {hand
                        ? t('study.hand.title', { hand: hand.name, combos: handCombos(hand.id) })
                        : t('study.hand.heading')}
                </h2>
                {hand && (
                    <ul
                        aria-label={t('study.hand.comboList')}
                        className={clsx('mb-3 grid gap-1.5', handCombos(hand.id) === 6 ? 'grid-cols-3' : 'grid-cols-4')}
                    >
                        {comboCards(hand.name).map((cards) => (
                            <ComboTile
                                key={cards.map((card) => card.value + card.suit).join('')}
                                cards={cards}
                                choices={choices}
                                frequencies={row}
                            />
                        ))}
                    </ul>
                )}
                {hand ? (
                    <ul className="flex flex-col gap-1.5 text-sm">
                        {choices.map((choice, index) => (
                            <li
                                key={index}
                                className={clsx('flex items-center gap-2', (row[index] ?? 0) === 0 && 'opacity-50')}
                            >
                                <Swatch color={choice.color} />
                                <span className="flex-1 text-fg">{choice.label}</span>
                                <span className="text-fg-muted tabular-nums">
                                    {formatNumber(language, row[index] ?? 0, 1)} %
                                </span>
                            </li>
                        ))}
                    </ul>
                ) : (
                    <p className="text-sm text-fg-muted">{t('study.hand.hint')}</p>
                )}
            </section>
        </div>
    );
};

export const SpotPanelSkeleton = () => (
    <LoadingArea className="flex w-full flex-col gap-2 lg:w-72 lg:shrink-0">
        <Skeleton className="mb-2 h-3 w-20 rounded-sm" />
        <Skeleton className="h-5 w-full rounded-sm" />
        <Skeleton className="h-5 w-full rounded-sm" />
    </LoadingArea>
);

export default SpotPanel;
