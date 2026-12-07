import { Suspense, type ReactNode } from 'react';
import { Outlet, useLocation } from 'react-router';
import HeaderMenu from '@/Components/HeaderMenu';
import PageErrorBoundary from '@/Components/PageErrorBoundary';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import { useDocumentTitle } from '@/Hooks/useDocumentTitle';

/** The visible title of the second-level pages (Profile, Settings). */
const TITLE_CLASS =
    'mb-6 text-[clamp(1.625rem,3.75vw,2rem)] leading-[1.2] font-normal tracking-[-0.035em] text-fg-strong';

/** Shown while a page's code downloads: a content block. */
const PageSkeleton = () => (
    <LoadingArea>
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

interface PageProps {
    title: string;
    /** Show the title on screen: only for second-level pages, reached from the user menu, not the header menu. */
    showTitle?: boolean;
    children: ReactNode;
}

/**
 * A page inside `MainLayout`: its title and its content. The title is the document title and a heading. Pages in the
 * header menu keep it for screen readers only, since the menu already shows where the user is; second-level pages
 * show it (`showTitle`).
 */
export const Page = ({ title, showTitle = false, children }: PageProps) => {
    useDocumentTitle(title);
    return (
        <>
            <h1 className={showTitle ? TITLE_CLASS : 'sr-only'}>{title}</h1>
            {children}
        </>
    );
};

export default MainLayout;
