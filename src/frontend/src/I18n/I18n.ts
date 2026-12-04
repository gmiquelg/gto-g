import { en } from './en';
import { es } from './es';
import type { Messages, TranslationKey, TranslationValues } from './Messages';

export type { TranslationKey, TranslationValues } from './Messages';

export const LANGUAGES = ['en', 'es'] as const;

export type Language = (typeof LANGUAGES)[number];

const MESSAGES: Readonly<Record<Language, Messages>> = { en, es };

export function isLanguage(value: unknown): value is Language {
    return LANGUAGES.includes(value as Language);
}

/** Spanish when the device's preferred language is Spanish, otherwise English. */
export function detectLanguage(deviceLanguages: readonly string[]): Language {
    const preferred = deviceLanguages[0]?.toLowerCase() ?? '';
    return preferred === 'es' || preferred.startsWith('es-') ? 'es' : 'en';
}

function lookup(messages: Messages, key: string): string | undefined {
    let node: unknown = messages;
    for (const part of key.split('.')) {
        if (typeof node !== 'object' || node === null || !Object.hasOwn(node, part)) return undefined;
        node = (node as Record<string, unknown>)[part];
    }
    return typeof node === 'string' ? node : undefined;
}

/** True when `key` names a text, for keys that come as data (for example menu names from the database). */
export function isTranslationKey(key: string): key is TranslationKey {
    return lookup(en, key) !== undefined;
}

/** The text of `key` in `language`, with each `{name}` placeholder replaced by `values.name`. */
export function translate(language: Language, key: TranslationKey, values?: TranslationValues): string {
    const text = lookup(MESSAGES[language], key) ?? key;
    if (!values) return text;
    return text.replace(/\{(\w+)\}/g, (placeholder, name: string) =>
        Object.hasOwn(values, name) ? String(values[name]) : placeholder,
    );
}
