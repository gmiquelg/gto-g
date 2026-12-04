const GreyTitleLayout = ({ title }: { title: string }) => (
    <header className="w-full bg-neutral-200">
        <div className="mx-auto flex max-w-[95rem] px-4 py-6">
            <h2 className="mb-[8px] text-4xl font-extrabold tracking-[-0.24px] text-title">{title}</h2>
        </div>
    </header>
);

export default GreyTitleLayout;
