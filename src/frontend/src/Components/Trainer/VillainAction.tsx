import type { ActionRecord } from '@/Poker/PreflopEngine';
import SeatLabel from './SeatLabel';

const VillainAction = ({ action, placement }: { action: ActionRecord; placement: string }) => (
    <SeatLabel placement={placement} className="z-20 text-danger-100">
        {action.action === 'raise' && `Raise ${action.size}BB`}
        {action.action === 'call' && `Call ${action.size}BB`}
        {action.action === 'fold' && 'Fold'}
    </SeatLabel>
);

export default VillainAction;
