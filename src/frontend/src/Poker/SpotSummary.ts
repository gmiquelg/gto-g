import { handCombos, HAND_COUNT, TOTAL_COMBOS } from './HandGrid';

export interface ChoiceShare {
    /** Share of all 1,326 starting combos that take this choice, in percent. */
    share: number;
    combos: number;
}

/**
 * How often each choice is taken over all hands, weighting each hand by its combos (pairs 6, suited 4, offsuit 12).
 * `strategy` has 169 rows in hand-ID order with one percentage per choice; the shares add up to 100.
 */
export function summarize(strategy: readonly (readonly number[])[], choiceCount: number): ChoiceShare[] {
    const combos = Array<number>(choiceCount).fill(0);
    strategy.slice(0, HAND_COUNT).forEach((row, index) => {
        const weight = handCombos(index + 1);
        row.forEach((frequency, choice) => {
            combos[choice] = (combos[choice] ?? 0) + (weight * frequency) / 100;
        });
    });
    return combos.map((count) => ({ combos: count, share: (count / TOTAL_COMBOS) * 100 }));
}
