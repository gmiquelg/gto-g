import { useEffect, type ReactNode } from 'react';
import Footer from '@/Components/Footer';
import HeaderMenu from '@/Components/HeaderMenu';

interface MainLayoutProps {
    title: string;
    children: ReactNode;
}

const MainLayout = ({ title, children }: MainLayoutProps) => {
    useEffect(() => {
        document.title = `${title} | GTO-G`;
    }, [title]);

    return (
        <div className="flex min-h-screen w-full flex-col bg-neutral-100 text-gray-800">
            <HeaderMenu />
            <main className="flex-1">{children}</main>
            <Footer />
        </div>
    );
};

export default MainLayout;
