import clsx from 'clsx';
import type { ReactNode } from 'react';

interface SelectButtonProps {
    selected: boolean;
    onClick: () => void;
    children: ReactNode;
}

/** Position and range selector button. */
const SelectButton = ({ selected, onClick, children }: SelectButtonProps) => (
    <button
        type="button"
        aria-pressed={selected}
        onClick={onClick}
        className={clsx(
            'inline-flex min-h-10 items-center rounded-lg border px-3.5 text-base font-medium transition-colors',
            selected
                ? 'border-brand bg-brand text-on-brand hover:bg-brand-hover'
                : 'border-line bg-panel text-fg-soft hover:border-brand hover:text-brand-fg',
        )}
    >
        {children}
    </button>
);

export default SelectButton;
