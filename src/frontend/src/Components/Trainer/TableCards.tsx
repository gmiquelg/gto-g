import type { Card as CardModel } from '@/Poker/Cards';
import Card from './Card';

const BOARD_SIZE = 5;

const SLOTS = Array.from({ length: BOARD_SIZE }, (_, slot) => slot);

const TableCards = ({ cards }: { cards: readonly CardModel[] }) => (
    <div className="flex w-[15rem] gap-1 rounded-md border border-neutral-400 bg-neutral-300 p-1 shadow-xl">
        {SLOTS.map((slot) => (
            <Card key={slot} card={cards[slot]} />
        ))}
    </div>
);

export default TableCards;
