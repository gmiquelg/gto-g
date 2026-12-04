import clsx from 'clsx';
import type { ReactNode } from 'react';
import { Icons } from '../Icons';

/** Small label next to a seat (blind or villain action); `placement` positions it around the seat. */
const SeatLabel = ({
    placement,
    className,
    children,
}: {
    placement: string;
    className: string;
    children: ReactNode;
}) => {
    const CircleIcon = Icons.circle;
    return (
        <span
            className={clsx(
                'absolute flex items-center gap-1 text-[9px] font-medium whitespace-nowrap opacity-70',
                placement,
                className,
            )}
        >
            <CircleIcon aria-hidden className="size-[8px]" />
            {children}
        </span>
    );
};

export default SeatLabel;
