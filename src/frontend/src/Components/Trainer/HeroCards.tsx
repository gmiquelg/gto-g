import type { Card as CardModel } from '@/Poker/Cards';
import Card from './Card';

const HeroCards = ({ cards }: { cards: readonly CardModel[] }) => (
    <div className="absolute top-1/2 right-0 z-40 flex w-full translate-x-[5rem] -translate-y-1/2 scale-75 gap-1">
        {cards.map((card) => (
            <Card key={`${card.value}${card.suit}`} card={card} />
        ))}
    </div>
);

export default HeroCards;
