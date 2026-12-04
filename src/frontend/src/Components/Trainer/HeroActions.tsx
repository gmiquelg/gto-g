import { useTranslation } from '@/Hooks/usePreferences';
import type { Action } from '@/Poker/RangeActions';

interface HeroActionsProps {
    toCall: number;
    onAction: (action: Action) => void;
}

/** CALL is only offered when facing a raise (more than the big blind to call). */
const HeroActions = ({ toCall, onAction }: HeroActionsProps) => {
    const { t } = useTranslation();
    return (
        <div className="flex gap-3">
            <button
                type="button"
                onClick={() => onAction('fold')}
                className="inline-flex min-h-11 items-center rounded-[0.65rem] bg-control px-5 font-medium text-fg-strong transition-colors hover:bg-control-hover"
            >
                {t('trainer.heroActions.fold')}
            </button>
            {toCall > 1 && (
                <button
                    type="button"
                    onClick={() => onAction('call')}
                    className="inline-flex min-h-11 items-center rounded-[0.65rem] bg-brand px-5 font-medium text-on-brand transition-colors hover:bg-brand-hover"
                >
                    {t('trainer.heroActions.call', { amount: toCall })}
                </button>
            )}
            <button
                type="button"
                onClick={() => onAction('raise')}
                className="inline-flex min-h-11 items-center rounded-[0.65rem] bg-danger px-5 font-medium text-white transition-colors hover:bg-danger-hover"
            >
                {t('trainer.heroActions.raise')}
            </button>
        </div>
    );
};

export default HeroActions;
