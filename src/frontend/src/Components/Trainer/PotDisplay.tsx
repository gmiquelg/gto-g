const PotDisplay = ({ pot }: { pot: number }) => (
    <div className="absolute left-1/2 -translate-x-1/2 translate-y-[4rem] rounded-md border border-neutral-400 bg-neutral-300 px-3 py-1 text-xs font-bold whitespace-nowrap text-brand-100 shadow-lg">
        Pot: {pot}BB
    </div>
);

export default PotDisplay;
