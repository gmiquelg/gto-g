import clsx from 'clsx';
import type { Card as CardModel, Suit } from '@/Poker/Cards';
import { SUIT_ICONS } from '../Icons';

const SUIT_STYLES: Readonly<Record<Suit, { background: string; icon: string }>> = {
    s: { background: 'bg-suit-spade', icon: 'text-suit-spade-icon' },
    h: { background: 'bg-suit-heart', icon: 'text-suit-heart-icon' },
    d: { background: 'bg-suit-diamond', icon: 'text-suit-diamond-icon' },
    c: { background: 'bg-suit-club', icon: 'text-suit-club-icon' },
};

/** A face-up card, or an empty slot when `card` is undefined. */
const Card = ({ card }: { card?: CardModel }) => {
    if (!card) {
        return (
            <div
                data-testid="empty-card"
                className="flex h-[4rem] w-full items-center justify-center rounded-lg border border-neutral-400 bg-neutral-400 opacity-50"
            >
                <span className="text-xl font-bold text-gray-500">-</span>
            </div>
        );
    }

    const style = SUIT_STYLES[card.suit];
    const SuitIcon = SUIT_ICONS[card.suit];

    return (
        <div
            data-testid="card"
            className={clsx(
                'relative flex h-[4rem] w-full flex-col items-center justify-center overflow-hidden rounded-lg shadow-xl',
                style.background,
            )}
        >
            <div className="pointer-events-none z-10 text-4xl font-bold text-white">{card.value}</div>
            <div className={clsx('pointer-events-none absolute left-[5%] opacity-80', style.icon)}>
                <SuitIcon aria-hidden className="size-[1em] fill-current text-6xl" />
            </div>
        </div>
    );
};

export default Card;
