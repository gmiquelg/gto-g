import clsx from 'clsx';
import { useState } from 'react';
import type { Position } from '@/Api/PositionsApi';
import LoadError from '@/Components/LoadError';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import type { Request } from '@/Hooks/useRequest';
import type { Role, Roles } from '@/Hooks/useTrainerSession';
import type { Card } from '@/Poker/Cards';
import type { ActionRecord } from '@/Poker/PreflopEngine';
import { positionIndexAtSeat, SEAT_COUNT } from '@/Poker/SeatLayout';
import Blinds from './Blinds';
import Bubbles from './Bubbles';
import HeroCards from './HeroCards';
import PotDisplay from './PotDisplay';
import RoleSelection from './RoleSelection';
import TableCards from './TableCards';
import VillainAction from './VillainAction';

/** Seat placement, clockwise from the top. Mobile: vertical table; desktop (lg): horizontal table. */
const SEAT_STYLES = [
    'top-0 -translate-y-1/2 lg:top-0 lg:left-1/4 lg:-translate-x-1/2 lg:-translate-y-1/2',
    'top-1/4 right-0 translate-x-1/2 -translate-y-1/2 lg:top-0 lg:right-1/4 lg:translate-x-1/2 lg:-translate-y-1/2',
    'top-3/4 right-0 translate-x-1/2 -translate-y-1/2 lg:top-1/2 lg:right-0',
    'bottom-0 translate-y-1/2 lg:right-1/4 lg:bottom-0 lg:translate-x-1/2 lg:translate-y-1/2',
    'top-3/4 left-0 -translate-x-1/2 -translate-y-1/2 lg:top-3/4 lg:left-1/4 lg:-translate-x-1/2 lg:translate-y-1/4',
    'top-1/4 left-0 -translate-x-1/2 -translate-y-1/2 lg:top-1/2 lg:left-0',
] as const;

/** Placement of the blind / villain action label of each seat. */
const LABEL_STYLES = [
    'top-full left-1/2 -translate-x-1/2 lg:top-full lg:left-1/2 lg:-translate-x-1/2',
    'top-full right-0 lg:top-full lg:right-1/3 lg:left-auto',
    'right-0 bottom-full lg:top-1/2 lg:right-full lg:mr-2 lg:-translate-y-1/2',
    'bottom-full left-1/2 -translate-x-0 lg:right-1/4 lg:bottom-full lg:left-auto',
    'bottom-full left-0 lg:bottom-full lg:left-1/4',
    'top-full left-0 lg:top-1/2 lg:left-full lg:ml-2 lg:-translate-y-1/2',
] as const;

const SEATS = Array.from({ length: SEAT_COUNT }, (_, seat) => seat);

/** Size of a seat, shared by the seats and their skeletons. */
const SEAT_SIZE = 'absolute h-[4rem] w-[4rem] lg:h-[4.5rem] lg:w-[4.5rem]';

interface TableProps {
    positions: readonly Position[];
    /** The seats show once the positions are loaded; before that, skeletons or the error. */
    positionsLoad: Request<Position[]>;
    boardCards: readonly Card[];
    roles: Roles;
    isTraining: boolean;
    heroCards: readonly Card[];
    rotationOffset: number;
    pot: number | undefined;
    lastVillainAction: ActionRecord | undefined;
    onSetRole: (positionId: number, role: Role) => void;
    onClearRole: (positionId: number) => void;
}

const Table = ({
    positions,
    positionsLoad,
    boardCards,
    roles,
    isTraining,
    heroCards,
    rotationOffset,
    pot,
    lastVillainAction,
    onSetRole,
    onClearRole,
}: TableProps) => {
    const [hoveredPositionId, setHoveredPositionId] = useState<number | null>(null);

    return (
        <div className="relative flex h-[30rem] w-[20rem] items-center justify-center rounded-full border-2 border-line-subtle lg:h-[15rem] lg:w-[35rem]">
            <TableCards cards={boardCards} />

            {isTraining && pot !== undefined && <PotDisplay pot={pot} />}

            {(positionsLoad.status === 'loading' || positionsLoad.status === 'idle') && (
                <LoadingArea>
                    {SEATS.map((seat) => (
                        <Skeleton key={seat} className={clsx(SEAT_SIZE, 'rounded-full', SEAT_STYLES[seat])} />
                    ))}
                </LoadingArea>
            )}

            {positionsLoad.status === 'error' && (
                <LoadError
                    error={positionsLoad.error}
                    onRetry={positionsLoad.retry}
                    className="absolute top-full mt-6 justify-center"
                />
            )}

            {positionsLoad.status === 'ready' &&
                SEATS.map((seat) => {
                    const position = positions[positionIndexAtSeat(seat, rotationOffset)];
                    const role = position ? roles[position.id] : undefined;
                    const isHero = role === 'hero';
                    const isVillain = role === 'villain';
                    const labelStyle = LABEL_STYLES[seat] ?? '';
                    const villainActed = isVillain && lastVillainAction !== undefined;

                    return (
                        <div
                            key={seat}
                            data-testid={`seat-${seat}`}
                            className={clsx(SEAT_SIZE, 'transition-all duration-200', SEAT_STYLES[seat])}
                            onMouseEnter={() => position && !isTraining && setHoveredPositionId(position.id)}
                            onMouseLeave={() => setHoveredPositionId(null)}
                        >
                            {isTraining && isHero && heroCards.length > 0 && <HeroCards cards={heroCards} />}

                            {isTraining && villainActed && (
                                <VillainAction action={lastVillainAction} placement={labelStyle} />
                            )}

                            {position && !isTraining && (
                                <RoleSelection
                                    role={role}
                                    showMenu={hoveredPositionId === position.id}
                                    onSetRole={(newRole) => onSetRole(position.id, newRole)}
                                    onClearRole={() => onClearRole(position.id)}
                                />
                            )}

                            {isTraining && !villainActed && position && (
                                <Blinds positionName={position.name} placement={labelStyle} />
                            )}

                            <Bubbles positionName={position?.name} role={role} isTraining={isTraining} />
                        </div>
                    );
                })}
        </div>
    );
};

export default Table;
