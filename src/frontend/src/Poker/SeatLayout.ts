export const SEAT_COUNT = 6;

/** Seat index (0–5, clockwise from the top) where the hero is shown during training. */
export const HERO_SEAT = 3;

/** Rotation that moves the position at `heroIndex` to the hero seat. */
export function rotationForHero(heroIndex: number): number {
    return (HERO_SEAT - heroIndex + SEAT_COUNT) % SEAT_COUNT;
}

/** Index of the position shown at `seat` for a given rotation. */
export function positionIndexAtSeat(seat: number, rotation: number): number {
    return (seat - rotation + SEAT_COUNT) % SEAT_COUNT;
}
