import { Suspense, type ReactNode } from 'react';
import { Outlet, useLocation } from 'react-router';
import HeaderMenu from '@/Components/HeaderMenu';
import PageErrorBoundary from '@/Components/PageErrorBoundary';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import { useDocumentTitle } from '@/Hooks/useDocumentTitle';

const TITLE_CLASS =
    'mb-6 text-[clamp(1.625rem,3.75vw,2rem)] leading-[1.2] font-normal tracking-[-0.035em] text-fg-strong';

/** Shown while a page's code downloads: its title and a content block. */
const PageSkeleton = () => (
    <LoadingArea>
        <Skeleton className="mb-6 h-[1.2em] w-48 rounded-lg text-[clamp(1.625rem,3.75vw,2rem)]" />
        <Skeleton className="h-48 w-full rounded-2xl" />
    </LoadingArea>
);

/**
 * Route layout of the pages behind the login: the header stays while pages change, and each page loads on demand
 * with a skeleton. A page that fails shows a message instead of a blank screen.
 */
const MainLayout = () => {
    const { pathname } = useLocation();

    return (
        <div className="flex min-h-screen w-full flex-col bg-page text-fg">
            <HeaderMenu />
            <main className="flex-1 px-[var(--page-gutter)] pt-8 pb-12">
                <div className="mx-auto w-full max-w-[var(--content-max-width)]">
                    <PageErrorBoundary key={pathname}>
                        <Suspense fallback={<PageSkeleton />}>
                            <Outlet />
                        </Suspense>
                    </PageErrorBoundary>
                </div>
            </main>
        </div>
    );
};

/** A page inside `MainLayout`: its title, which is also the document title, and its content. */
export const Page = ({ title, children }: { title: string; children: ReactNode }) => {
    useDocumentTitle(title);
    return (
        <>
            <h1 className={TITLE_CLASS}>{title}</h1>
            {children}
        </>
    );
};

export default MainLayout;
