import type { ReactNode } from 'react';
import { Logo } from '@/Components/HeaderMenu';
import PreferenceSwitches from '@/Components/PreferenceSwitches';
import { useDocumentTitle } from '@/Hooks/useDocumentTitle';

/** Pages used without an account (login, signup, password reset): the top bar without the menus, and a card. */
const AuthLayout = ({ title, children }: { title: string; children: ReactNode }) => {
    useDocumentTitle(title);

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
                    <h1 className="mb-7 text-[clamp(1.625rem,3.75vw,2rem)] leading-[1.2] font-normal tracking-[-0.035em] text-fg-strong">
                        {title}
                    </h1>
                    {children}
                </div>
            </main>
        </div>
    );
};

export default AuthLayout;
