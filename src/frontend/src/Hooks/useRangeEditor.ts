import { useCallback, useState } from 'react';
import type { Position } from '@/Api/PositionsApi';
import { getRangeActions, getRanges, saveHandActions, type Range, type RangeAction } from '@/Api/StudyApi';
import type { ActionFrequency } from '@/Poker/RangeActions';
import { usePositions } from './usePositions';
import { useRequest, type Request } from './useRequest';

export interface RangeEditor {
    positions: Request<Position[]>;
    selectedPosition: Position | null;
    /** Ranges of the selected position; `idle` until one is selected. */
    ranges: Request<Range[]>;
    selectedRange: Range | null;
    /** Hand actions of the selected range; `idle` until one is selected. */
    rangeActions: Request<RangeAction[]>;
    selectPosition: (position: Position) => void;
    selectRange: (range: Range) => void;
    /** Saves one hand of the selected range and shows the saved rows. Rejects with the error on failure. */
    saveHand: (handId: number, actions: readonly ActionFrequency[]) => Promise<void>;
}

/** Study page state: position → range → hand actions. */
export function useRangeEditor(): RangeEditor {
    const positions = usePositions();
    const [selectedPosition, setSelectedPosition] = useState<Position | null>(null);
    const [selectedRange, setSelectedRange] = useState<Range | null>(null);
    const ranges = useRequest(selectedPosition?.id ?? null, getRanges);
    const rangeActions = useRequest(selectedRange?.id ?? null, getRangeActions);
    const { update: updateRangeActions } = rangeActions;

    const selectPosition = useCallback(
        (position: Position) => {
            if (selectedPosition?.id === position.id) return;
            setSelectedPosition(position);
            setSelectedRange(null);
        },
        [selectedPosition],
    );

    const selectRange = useCallback((range: Range) => {
        setSelectedRange((current) => (current?.id === range.id ? current : range));
    }, []);

    const saveHand = useCallback(
        async (handId: number, actions: readonly ActionFrequency[]) => {
            if (!selectedRange) return;
            const saved = await saveHandActions(selectedRange.id, handId, actions);
            updateRangeActions(selectedRange.id, (current) => [
                ...current.filter((action) => action.handId !== handId),
                ...saved,
            ]);
        },
        [selectedRange, updateRangeActions],
    );

    return { positions, selectedPosition, ranges, selectedRange, rangeActions, selectPosition, selectRange, saveHand };
}
