import clsx from 'clsx';
import type { ReactNode } from 'react';
import { useTranslation } from '@/Hooks/usePreferences';

/** One placeholder block; give it the size and shape of the content it stands for. */
export const Skeleton = ({ className }: { className?: string }) => (
    <span aria-hidden className={clsx('skeleton block', className)} />
);

/** An area that is loading: announced once to screen readers, with its skeleton blocks inside. */
export const LoadingArea = ({ className, children }: { className?: string; children: ReactNode }) => {
    const { t } = useTranslation();
    return (
        <div role="status" aria-label={t('common.loading')} aria-busy className={className}>
            {children}
        </div>
    );
};
