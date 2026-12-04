import { useTranslation } from '@/Hooks/usePreferences';
import type { Role } from '@/Hooks/useTrainerSession';
import { Icons } from '../Icons';

interface RoleSelectionProps {
    role: Role | undefined;
    showMenu: boolean;
    onSetRole: (role: Role) => void;
    onClearRole: () => void;
}

/** HERO/VILLAIN menu on hover and a clear button once a role is set. Only shown while not training. */
const RoleSelection = ({ role, showMenu, onSetRole, onClearRole }: RoleSelectionProps) => {
    const CloseIcon = Icons.close;
    const { t } = useTranslation();

    if (role) {
        return (
            <button
                type="button"
                aria-label={t('trainer.clearRole')}
                onClick={onClearRole}
                className="absolute -top-1 -right-2 z-30 flex h-5 w-5 items-center justify-center rounded-full border border-control-hover bg-control text-fg-muted transition-all"
            >
                <CloseIcon aria-hidden className="size-[1em]" />
            </button>
        );
    }

    if (!showMenu) return null;

    return (
        <div className="absolute -top-12 left-1/2 z-20 -translate-x-1/2 pb-4">
            <div className="flex gap-1 rounded-md border border-line bg-raised p-1 shadow-md">
                <button
                    type="button"
                    onClick={() => onSetRole('hero')}
                    className="rounded-sm bg-brand px-2 py-1 text-[10px] font-medium whitespace-nowrap text-on-brand uppercase transition-colors hover:bg-white"
                >
                    {t('trainer.roles.hero')}
                </button>
                <button
                    type="button"
                    onClick={() => onSetRole('villain')}
                    className="rounded-sm bg-danger px-2 py-1 text-[10px] font-medium whitespace-nowrap text-white uppercase transition-colors hover:bg-danger-active"
                >
                    {t('trainer.roles.villain')}
                </button>
            </div>
        </div>
    );
};

export default RoleSelection;
