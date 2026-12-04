import { Component, type ErrorInfo, type ReactNode } from 'react';
import { useTranslation } from '@/Hooks/usePreferences';

const PageError = () => {
    const { t } = useTranslation();
    return (
        <div role="alert" className="flex flex-col items-start gap-3">
            <h1 className="text-[clamp(1.625rem,3.75vw,2rem)] leading-[1.2] font-normal tracking-[-0.035em] text-fg-strong">
                {t('pageError.title')}
            </h1>
            <p className="text-fg-muted">{t('pageError.message')}</p>
            <button
                type="button"
                onClick={() => window.location.reload()}
                className="inline-flex min-h-11 items-center rounded-[0.65rem] bg-brand px-5 font-medium text-on-brand transition-colors hover:bg-brand-hover"
            >
                {t('pageError.reload')}
            </button>
        </div>
    );
};

interface PageErrorBoundaryProps {
    children: ReactNode;
}

/**
 * Shows a message with a reload button when a page fails to render or its code fails to download, instead of a
 * blank screen. Give it the path as `key`, so moving to another page clears the error.
 */
class PageErrorBoundary extends Component<PageErrorBoundaryProps, { failed: boolean }> {
    state = { failed: false };

    static getDerivedStateFromError() {
        return { failed: true };
    }

    componentDidCatch(error: unknown, info: ErrorInfo) {
        console.error('Page failed to render', error, info.componentStack);
    }

    render() {
        return this.state.failed ? <PageError /> : this.props.children;
    }
}

export default PageErrorBoundary;
