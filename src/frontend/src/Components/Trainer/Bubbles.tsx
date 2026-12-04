import clsx from 'clsx';
import type { Role } from '@/Hooks/useTrainerSession';

interface BubblesProps {
    positionName: string | undefined;
    role: Role | undefined;
    isTraining: boolean;
}

const ROLE_STYLES: Readonly<Record<Role, string>> = {
    hero: 'bg-neutral-300 border-brand-100 shadow-glow-brand text-brand-100',
    villain: 'bg-neutral-300 border-danger-100 shadow-glow-danger text-danger-100',
};

/** The round seat with the position name and, when set, its role. Seats without a role fade while training. */
const Bubbles = ({ positionName, role, isTraining }: BubblesProps) => {
    const idleStyle = isTraining
        ? 'bg-neutral-100 border-neutral-300 text-neutral-300'
        : 'bg-neutral-300 border-neutral-400 text-gray-200 hover:border-brand-100/50';

    return (
        <div
            className={clsx(
                'flex h-full w-full flex-col items-center justify-center rounded-full border-4 font-bold transition-all duration-300',
                role ? ROLE_STYLES[role] : idleStyle,
            )}
        >
            <span className={isTraining && !role ? 'text-sm' : 'text-lg'}>{positionName ?? '?'}</span>
            {role && <span className="text-[10px] tracking-widest uppercase opacity-80">{role}</span>}
        </div>
    );
};

export default Bubbles;
