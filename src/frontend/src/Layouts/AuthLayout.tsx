import { Suspense, type ReactNode } from 'react';
import { Outlet, useLocation } from 'react-router';
import { Logo } from '@/Components/HeaderMenu';
import PageErrorBoundary from '@/Components/PageErrorBoundary';
import PreferenceSwitches from '@/Components/PreferenceSwitches';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import { useDocumentTitle } from '@/Hooks/useDocumentTitle';

/** Shown in the card while the page's code downloads: a title and two fields. */
const AuthPageSkeleton = () => (
    <LoadingArea className="flex flex-col gap-4">
        <Skeleton className="mb-3 h-[1.2em] w-40 rounded-lg text-[clamp(1.625rem,3.75vw,2rem)]" />
        <Skeleton className="h-11 w-full rounded-[0.65rem]" />
        <Skeleton className="h-11 w-full rounded-[0.65rem]" />
        <Skeleton className="mt-2 h-11 w-full rounded-[0.65rem]" />
    </LoadingArea>
);

/**
 * Route layout of the pages used without an account (login, signup, password reset): the top bar without the
 * menus, and a card where each page loads on demand.
 */
const AuthLayout = () => {
    const { pathname } = useLocation();

    return (
        <div className="flex min-h-screen w-full flex-col bg-page text-fg">
            <header className="sticky top-0 z-30 bg-panel shadow-header">
                <div className="flex h-16 items-center justify-between gap-4 border-b border-line-header px-[var(--page-gutter)]">
                    <Logo />
                    <PreferenceSwitches compact />
                </div>
            </header>
            <main className="grid flex-1 place-items-center px-[var(--page-gutter)] pt-8 pb-12">
                <div className="w-full max-w-[28rem] rounded-2xl border border-line bg-panel p-[clamp(1.5rem,5vw,2.5rem)] shadow-dialog">
                    <PageErrorBoundary key={pathname}>
                        <Suspense fallback={<AuthPageSkeleton />}>
                            <Outlet />
                        </Suspense>
                    </PageErrorBoundary>
                </div>
            </main>
        </div>
    );
};

/** A page inside `AuthLayout`'s card: its title, which is also the document title, and its content. */
export const AuthPage = ({ title, children }: { title: string; children: ReactNode }) => {
    useDocumentTitle(title);
    return (
        <>
            <h1 className="mb-7 text-[clamp(1.625rem,3.75vw,2rem)] leading-[1.2] font-normal tracking-[-0.035em] text-fg-strong">
                {title}
            </h1>
            {children}
        </>
    );
};

export default AuthLayout;
