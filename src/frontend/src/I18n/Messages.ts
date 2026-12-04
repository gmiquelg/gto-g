import type { en } from './en';

/** The shape of `en` with any text as value: every language implements it. */
type Shape<T> = { readonly [K in keyof T]: T[K] extends string ? string : Shape<T[K]> };

export type Messages = Shape<typeof en>;

/** Dot path to every text, for example `trainer.start`. */
type Paths<T> = {
    [K in keyof T & string]: T[K] extends string ? K : `${K}.${Paths<T[K]>}`;
}[keyof T & string];

export type TranslationKey = Paths<Messages>;

export type TranslationValues = Readonly<Record<string, string | number>>;
