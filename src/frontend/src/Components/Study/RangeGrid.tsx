import clsx from 'clsx';
import type { RangeAction } from '@/Api/StudyApi';
import { GRID_HANDS } from '@/Poker/HandGrid';
import { ACTIONS, type ActionFrequency } from '@/Poker/RangeActions';
import { useTranslation } from '@/Hooks/usePreferences';
import { ACTION_BACKGROUNDS } from './ActionColors';
import RangeCell from './RangeCell';

const NO_ACTIONS: readonly RangeAction[] = [];

interface RangeGridProps {
    rangeActions: readonly RangeAction[];
    onSaveHand: (handId: number, actions: ActionFrequency[]) => Promise<void>;
}

/** 13×13 hand grid of one range, with its legend. */
const RangeGrid = ({ rangeActions, onSaveHand }: RangeGridProps) => {
    const { t } = useTranslation();
    const actionsByHand = Map.groupBy(rangeActions, (action) => action.handId);

    return (
        <div className="flex items-start gap-6">
            <div className="grid w-full max-w-[45rem] grid-cols-[repeat(13,1fr)] gap-[2px]">
                {GRID_HANDS.map((hand) => (
                    <RangeCell
                        key={hand.name}
                        handName={hand.name}
                        actions={actionsByHand.get(hand.id) ?? NO_ACTIONS}
                        onSave={(actions) => onSaveHand(hand.id, actions)}
                    />
                ))}
            </div>

            <div className="mt-1 flex min-w-[5rem] flex-col gap-2">
                <span className="mb-1 text-xs font-medium text-fg-subtle uppercase">{t('study.legend')}</span>
                {ACTIONS.map((action) => (
                    <div key={action} className="flex items-center gap-2">
                        <div className={clsx('h-4 w-4 rounded-xs', ACTION_BACKGROUNDS[action])} />
                        <span className="text-xs text-fg-faint">{t(`actions.${action}`)}</span>
                    </div>
                ))}
            </div>
        </div>
    );
};

export default RangeGrid;
