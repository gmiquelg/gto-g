import { useTranslation } from '@/Hooks/usePreferences';
import type { ActionRecord } from '@/Poker/PreflopEngine';
import SeatLabel from './SeatLabel';

const VillainAction = ({ action, placement }: { action: ActionRecord; placement: string }) => {
    const { t } = useTranslation();
    return (
        <SeatLabel placement={placement} className="z-20 text-danger-fg">
            {t(`trainer.villainActions.${action.action}`, { amount: action.size })}
        </SeatLabel>
    );
};

export default VillainAction;
