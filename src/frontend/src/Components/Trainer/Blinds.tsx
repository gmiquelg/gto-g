import SeatLabel from './SeatLabel';

const BLINDS: Readonly<Record<string, string>> = { SB: '0.5BB', BB: '1BB' };

/** Posted blind of the SB and BB seats. */
const Blinds = ({ positionName, placement }: { positionName: string; placement: string }) => {
    const blind = Object.hasOwn(BLINDS, positionName) ? BLINDS[positionName] : undefined;
    if (!blind) return null;
    return (
        <SeatLabel placement={placement} className="text-fg-strong">
            {blind}
        </SeatLabel>
    );
};

export default Blinds;
