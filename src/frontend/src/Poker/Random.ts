/** Returns a number in [0, 1), like Math.random. Injected so game logic can be tested with fixed sequences. */
export type RandomSource = () => number;

export const defaultRandom: RandomSource = () => Math.random();

/** Random integer in [0, max). */
export function randomIndex(max: number, random: RandomSource): number {
    return Math.floor(random() * max);
}
