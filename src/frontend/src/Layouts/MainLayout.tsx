import type { ReactNode } from 'react';
import HeaderMenu from '@/Components/HeaderMenu';
import { useDocumentTitle } from '@/Hooks/useDocumentTitle';

interface MainLayoutProps {
    title: string;
    children: ReactNode;
}

/** Pages behind the login: header, the page title, the and the content at the page width. */
const MainLayout = ({ title, children }: MainLayoutProps) => {
    useDocumentTitle(title);

    return (
        <div className="flex min-h-screen w-full flex-col bg-page text-fg">
            <HeaderMenu />
            <main className="flex-1 px-[var(--page-gutter)] pt-8 pb-12">
                <div className="mx-auto w-full max-w-[var(--content-max-width)]">
                    <h1 className="mb-6 text-[clamp(1.625rem,3.75vw,2rem)] leading-[1.2] font-normal tracking-[-0.035em] text-fg-strong">
                        {title}
                    </h1>
                    {children}
                </div>
            </main>
        </div>
    );
};

export default MainLayout;
