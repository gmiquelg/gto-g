import clsx from 'clsx';
import type { ApiError } from '@/Api/Http';
import { useTranslation } from '@/Hooks/usePreferences';
import { Icons } from './Icons';

interface LoadErrorProps {
    error: ApiError;
    onRetry: () => void;
    className?: string;
}

/** Shown in place of an area that could not load. The rest of the page keeps working. */
const LoadError = ({ error, onRetry, className }: LoadErrorProps) => {
    const { t } = useTranslation();
    const unreachable = error.kind === 'network' || error.kind === 'timeout';
    const RetryIcon = Icons.refresh;

    return (
        <div role="alert" className={clsx('flex flex-wrap items-center gap-x-3 gap-y-2 text-sm', className)}>
            <span className="text-fg-muted">{t(unreachable ? 'loadError.network' : 'loadError.other')}</span>
            <button
                type="button"
                onClick={onRetry}
                className="inline-flex min-h-9 items-center gap-2 rounded-lg border border-line px-3 font-medium text-fg transition-colors hover:border-brand hover:text-brand-fg"
            >
                <RetryIcon aria-hidden className="size-[1em]" />
                {t('common.retry')}
            </button>
        </div>
    );
};

export default LoadError;
