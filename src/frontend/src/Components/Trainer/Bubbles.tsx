import clsx from 'clsx';
import { useTranslation } from '@/Hooks/usePreferences';
import type { Role } from '@/Hooks/useTrainerSession';

interface BubblesProps {
    positionName: string | undefined;
    role: Role | undefined;
    isTraining: boolean;
}

const ROLE_STYLES: Readonly<Record<Role, string>> = {
    hero: 'bg-raised border-brand shadow-glow-brand text-brand-fg',
    villain: 'bg-raised border-danger shadow-glow-danger text-danger-fg',
};

/** The round seat with the position name and, when set, its role. Seats without a role fade while training. */
const Bubbles = ({ positionName, role, isTraining }: BubblesProps) => {
    const { t } = useTranslation();
    const idleStyle = isTraining
        ? 'bg-page border-line-subtle text-fg-ghost'
        : 'bg-raised border-line text-fg hover:border-brand/50';

    return (
        <div
            className={clsx(
                'flex h-full w-full flex-col items-center justify-center rounded-full border-2 font-medium transition-all duration-300',
                role ? ROLE_STYLES[role] : idleStyle,
            )}
        >
            <span className={isTraining && !role ? 'text-sm' : 'text-lg'}>{positionName ?? '?'}</span>
            {role && (
                <span className="text-[10px] tracking-widest uppercase opacity-80">{t(`trainer.roles.${role}`)}</span>
            )}
        </div>
    );
};

export default Bubbles;
