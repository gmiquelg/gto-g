import type { Action } from '@/Poker/RangeActions';

interface HeroActionsProps {
    toCall: number;
    onAction: (action: Action) => void;
}

/** CALL is only offered when facing a raise (more than the big blind to call). */
const HeroActions = ({ toCall, onAction }: HeroActionsProps) => (
    <div className="flex gap-3">
        <button
            type="button"
            onClick={() => onAction('fold')}
            className="flex items-center rounded-md bg-neutral-400 px-5 py-2 font-bold text-white transition-all hover:bg-neutral-500"
        >
            FOLD
        </button>
        {toCall > 1 && (
            <button
                type="button"
                onClick={() => onAction('call')}
                className="flex items-center rounded-md bg-brand-100 px-5 py-2 font-bold text-neutral-100 transition-all hover:bg-brand-200"
            >
                CALL {toCall}BB
            </button>
        )}
        <button
            type="button"
            onClick={() => onAction('raise')}
            className="flex items-center rounded-md bg-danger-100 px-5 py-2 font-bold text-white transition-all hover:bg-danger-hover"
        >
            RAISE
        </button>
    </div>
);

export default HeroActions;
