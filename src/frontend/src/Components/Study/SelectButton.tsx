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
            'rounded-md border-2 border-brand-100 px-3 py-1 font-bold hover:border-brand-200',
            selected
                ? 'bg-brand-100 text-neutral-100 hover:bg-brand-200 hover:text-neutral-100'
                : 'bg-neutral-200 text-brand-100 hover:bg-neutral-300 hover:text-brand-100',
        )}
    >
        {children}
    </button>
);

export default SelectButton;
