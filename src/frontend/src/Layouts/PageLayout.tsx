import type { ReactNode } from 'react';

const PageLayout = ({ children }: { children: ReactNode }) => (
    <div className="mx-auto w-full max-w-[95rem] px-4">{children}</div>
);

export default PageLayout;
