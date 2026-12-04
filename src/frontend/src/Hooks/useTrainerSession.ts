import { useCallback, useState } from 'react';
import type { Position } from '@/Api/PositionsApi';
import { applyHeroAction, createHand, type ActionRecord, type HandState } from '@/Poker/PreflopEngine';
import { defaultRandom, randomIndex, type RandomSource } from '@/Poker/Random';
import type { Action } from '@/Poker/RangeActions';
import { rotationForHero } from '@/Poker/SeatLayout';
import { usePositions } from './usePositions';
import type { Request } from './useRequest';

export type Role = 'hero' | 'villain';

/** Role per position id. */
export type Roles = Readonly<Record<number, Role>>;

/** Starting spot selector. Only `preflop` is dealt today; `flop` can be selected but has no effect yet. */
export type Stage = 'preflop' | 'flop';

export interface TrainerSession {
    /** Table positions; empty until they are loaded. */
    positions: Position[];
    positionsRequest: Request<Position[]>;
    stage: Stage;
    roles: Roles;
    isTraining: boolean;
    rotationOffset: number;
    hand: HandState | null;
    lastVillainAction: ActionRecord | undefined;
    setStage: (stage: Stage) => void;
    setRole: (positionId: number, role: Role) => void;
    clearRole: (positionId: number) => void;
    start: () => void;
    stop: () => void;
    act: (action: Action) => void;
}

const NO_POSITIONS: Position[] = [];

function withRole(roles: Roles, positionId: number, role: Role): Roles {
    const next: Record<number, Role> = {};
    for (const [id, current] of Object.entries(roles)) {
        if (current !== role) next[Number(id)] = current;
    }
    next[positionId] = role;
    return next;
}

function withoutRole(roles: Roles, positionId: number): Roles {
    const next: Record<number, Role> = { ...roles };
    delete next[positionId];
    return next;
}

function findByRole(positions: readonly Position[], roles: Roles, role: Role): Position | undefined {
    return positions.find((position) => roles[position.id] === role);
}

function pickOther(positions: readonly Position[], excluded: Position, random: RandomSource): Position {
    const available = positions.filter((position) => position.id !== excluded.id);
    return available[randomIndex(available.length, random)] as Position;
}

/** Hero and villain for a new hand: the pre-selected ones, the missing ones at random. */
function pickSeats(positions: readonly Position[], selections: Roles, random: RandomSource): [Position, Position] {
    const hero = findByRole(positions, selections, 'hero');
    const villain = findByRole(positions, selections, 'villain');
    if (hero && villain) return [hero, villain];
    if (hero) return [hero, pickOther(positions, hero, random)];
    if (villain) return [pickOther(positions, villain, random), villain];

    const heroIndex = randomIndex(positions.length, random);
    let villainIndex: number;
    do {
        villainIndex = randomIndex(positions.length, random);
    } while (villainIndex === heroIndex);
    return [positions[heroIndex] as Position, positions[villainIndex] as Position];
}

/** Trainer page state: seat selection, hand dealing and hero actions. */
export function useTrainerSession(random: RandomSource = defaultRandom): TrainerSession {
    const positionsRequest = usePositions();
    const positions = positionsRequest.data ?? NO_POSITIONS;
    const [stage, setStage] = useState<Stage>('preflop');
    const [selections, setSelections] = useState<Roles>({});
    const [roles, setRoles] = useState<Roles>({});
    const [isTraining, setIsTraining] = useState(false);
    const [rotationOffset, setRotationOffset] = useState(0);
    const [hand, setHand] = useState<HandState | null>(null);

    const setRole = useCallback((positionId: number, role: Role) => {
        setRoles((current) => withRole(current, positionId, role));
        setSelections((current) => withRole(current, positionId, role));
    }, []);

    const clearRole = useCallback((positionId: number) => {
        setRoles((current) => withoutRole(current, positionId));
        setSelections((current) => withoutRole(current, positionId));
    }, []);

    const start = useCallback(() => {
        if (positions.length < 2) return;
        const [hero, villain] = pickSeats(positions, selections, random);
        setRotationOffset(rotationForHero(positions.indexOf(hero)));
        setRoles({ [hero.id]: 'hero', [villain.id]: 'villain' });
        setHand(createHand(hero.name, villain.name, random));
        setIsTraining(true);
    }, [positions, selections, random]);

    const stop = useCallback(() => {
        setIsTraining(false);
        setRoles(selections);
        setRotationOffset(0);
        setHand(null);
    }, [selections]);

    const act = useCallback(
        (action: Action) => {
            if (hand) setHand(applyHeroAction(hand, action, random));
        },
        [hand, random],
    );

    const lastVillainAction = hand?.actionHistory.findLast((record) => record.position === hand.villainPosition);

    return {
        positions,
        positionsRequest,
        stage,
        roles,
        isTraining,
        rotationOffset,
        hand,
        lastVillainAction,
        setStage,
        setRole,
        clearRole,
        start,
        stop,
        act,
    };
}
