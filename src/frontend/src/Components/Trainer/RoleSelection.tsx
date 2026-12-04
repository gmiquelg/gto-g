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

    if (role) {
        return (
            <button
                type="button"
                aria-label="Clear role"
                onClick={onClearRole}
                className="absolute -top-1 -right-2 z-30 flex h-5 w-5 items-center justify-center rounded-full border border-neutral-500 bg-neutral-400 text-gray-400 transition-all"
            >
                <CloseIcon aria-hidden className="size-[1em]" />
            </button>
        );
    }

    if (!showMenu) return null;

    return (
        <div className="absolute -top-12 left-1/2 z-20 -translate-x-1/2 pb-4">
            <div className="flex gap-1 rounded-md border border-neutral-400 bg-neutral-300 p-1 shadow-xl">
                <button
                    type="button"
                    onClick={() => onSetRole('hero')}
                    className="rounded-sm bg-brand-100 px-2 py-1 text-[10px] font-bold whitespace-nowrap text-neutral-100 transition-colors hover:bg-white"
                >
                    HERO
                </button>
                <button
                    type="button"
                    onClick={() => onSetRole('villain')}
                    className="rounded-sm bg-danger-100 px-2 py-1 text-[10px] font-bold whitespace-nowrap text-white transition-colors hover:bg-danger-200"
                >
                    VILLAIN
                </button>
            </div>
        </div>
    );
};

export default RoleSelection;
