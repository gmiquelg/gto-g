import { useCallback, useEffect, useState } from 'react';
import type { Position } from '@/Api/PositionsApi';
import { getRangeActions, getRanges, saveHandActions, type Range, type RangeAction } from '@/Api/StudyApi';
import type { ActionFrequency } from '@/Poker/RangeActions';
import { isAbort } from './IsAbort';
import { usePositions } from './usePositions';

export interface RangeEditor {
    positions: Position[];
    selectedPosition: Position | null;
    ranges: Range[];
    selectedRange: Range | null;
    rangeActions: RangeAction[];
    selectPosition: (position: Position) => void;
    selectRange: (range: Range) => void;
    /** Saves one hand of the selected range and shows the saved rows. Rejects with the error on failure. */
    saveHand: (handId: number, actions: readonly ActionFrequency[]) => Promise<void>;
}

/** Study page state: position → range → hand actions. */
export function useRangeEditor(): RangeEditor {
    const { positions } = usePositions();
    const [selectedPosition, setSelectedPosition] = useState<Position | null>(null);
    const [ranges, setRanges] = useState<Range[]>([]);
    const [selectedRange, setSelectedRange] = useState<Range | null>(null);
    const [rangeActions, setRangeActions] = useState<RangeAction[]>([]);

    useEffect(() => {
        if (!selectedPosition) return;
        const controller = new AbortController();
        getRanges(selectedPosition.id, controller.signal)
            .then((loaded) => {
                setRanges(loaded);
                setSelectedRange(null);
                setRangeActions([]);
            })
            .catch((error: unknown) => {
                if (!isAbort(error)) console.error('Failed to fetch ranges', error);
            });
        return () => controller.abort();
    }, [selectedPosition]);

    useEffect(() => {
        if (!selectedRange) return;
        const controller = new AbortController();
        getRangeActions(selectedRange.id, controller.signal)
            .then(setRangeActions)
            .catch((error: unknown) => {
                if (!isAbort(error)) console.error('Failed to fetch range actions', error);
            });
        return () => controller.abort();
    }, [selectedRange]);

    const selectPosition = useCallback(
        (position: Position) => {
            if (selectedPosition?.id === position.id) return;
            setSelectedPosition(position);
            setRanges([]);
        },
        [selectedPosition],
    );

    const selectRange = useCallback(
        (range: Range) => {
            if (selectedRange?.id === range.id) return;
            setSelectedRange(range);
        },
        [selectedRange],
    );

    const saveHand = useCallback(
        async (handId: number, actions: readonly ActionFrequency[]) => {
            if (!selectedRange) return;
            const saved = await saveHandActions(selectedRange.id, handId, actions);
            setRangeActions((current) => [...current.filter((action) => action.handId !== handId), ...saved]);
        },
        [selectedRange],
    );

    return { positions, selectedPosition, ranges, selectedRange, rangeActions, selectPosition, selectRange, saveHand };
}
