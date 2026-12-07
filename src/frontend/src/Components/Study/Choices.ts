import type { SpotChoice } from '@/Api/FormatsApi';
import type { Translate } from '@/Hooks/usePreferences';
import type { Language } from '@/I18n/I18n';
import type { ActionKind } from '@/Poker/SpotPath';

const RAISE_COLORS = ['bg-action-raise-1', 'bg-action-raise-2', 'bg-action-raise-3'] as const;

const KIND_COLORS: Readonly<Record<Exclude<ActionKind, 'raise'>, string>> = {
    fold: 'bg-action-fold',
    check: 'bg-action-check',
    call: 'bg-action-call',
    allin: 'bg-action-allin',
};

/** Background class of each choice: raises get darker as their size grows, all-in is the darkest. */
export function choiceColors(choices: readonly SpotChoice[]): string[] {
    const raiseSizes = [
        ...new Set(choices.filter((choice) => choice.kind === 'raise').map((choice) => choice.sizeBb ?? 0)),
    ].sort((a, b) => a - b);
    return choices.map((choice) => {
        if (choice.kind !== 'raise') return KIND_COLORS[choice.kind];
        const rank = raiseSizes.indexOf(choice.sizeBb ?? 0);
        return RAISE_COLORS[Math.min(rank, RAISE_COLORS.length - 1)] ?? RAISE_COLORS[0];
    });
}

/** A number of big blinds or a percentage, with at most `digits` decimals, in the reader's language. */
export function formatNumber(language: Language, value: number, digits = 2): string {
    return new Intl.NumberFormat(language, { maximumFractionDigits: digits }).format(value);
}

/** Calling to a total of 1 BB preflop only happens when nobody has raised: a limp. */
const LIMP_TOTAL_BB = 1;

/** "Fold", "Call 2.5", "Limp", "Raise 7.5", "All-in 100": the total put in after the action. */
export function choiceLabel(t: Translate, language: Language, kind: ActionKind, sizeBb: number | null): string {
    const size = sizeBb === null ? '' : formatNumber(language, sizeBb);
    switch (kind) {
        case 'fold':
            return t('study.choices.fold');
        case 'check':
            return t('study.choices.check');
        case 'call':
            if (sizeBb === LIMP_TOTAL_BB) return t('study.choices.limp');
            return size ? t('study.choices.call', { size }) : t('study.choices.callPlain');
        case 'raise':
            return t('study.choices.raise', { size });
        case 'allin':
            return size ? t('study.choices.allin', { size }) : t('study.choices.allinPlain');
    }
}
