export const PASSWORD_MIN_LENGTH = 8;

/** The parts of the password rule, in the order they are shown. */
export const PASSWORD_RULES = ['length', 'uppercase', 'lowercase', 'number', 'special'] as const;

export type PasswordRule = (typeof PASSWORD_RULES)[number];

const RULE_CHECKS: Readonly<Record<PasswordRule, (password: string) => boolean>> = {
    length: (password) => password.length >= PASSWORD_MIN_LENGTH,
    uppercase: (password) => /\p{Lu}/u.test(password),
    lowercase: (password) => /\p{Ll}/u.test(password),
    number: (password) => /\p{Nd}/u.test(password),
    special: (password) => /[^\p{L}\p{Nd}\s]/u.test(password),
};

/** The rules `password` does not meet yet; empty when it is valid. */
export function missingPasswordRules(password: string): PasswordRule[] {
    return PASSWORD_RULES.filter((rule) => !RULE_CHECKS[rule](password));
}

/** A simple shape check (something@domain.tld); the confirmation email will be the real check later. */
export function isValidEmail(email: string): boolean {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim());
}

/** Emails are unique and compared without case or surrounding spaces. */
export function normalizeEmail(email: string): string {
    return email.trim().toLowerCase();
}

export type FieldError = 'required' | 'invalidEmail' | 'emailTaken' | 'weakPassword' | 'mismatch' | 'wrongPassword';

export interface SignUpForm {
    name: string;
    surname: string;
    email: string;
    password: string;
    repeatPassword: string;
}

export type SignUpErrors = Partial<Record<keyof SignUpForm, FieldError>>;

/** Errors of each signup field that can be checked without the stored accounts. */
export function validateSignUp(form: SignUpForm): SignUpErrors {
    const errors: SignUpErrors = {};
    if (!form.name.trim()) errors.name = 'required';
    if (!form.surname.trim()) errors.surname = 'required';
    if (!form.email.trim()) errors.email = 'required';
    else if (!isValidEmail(form.email)) errors.email = 'invalidEmail';
    if (!form.password) errors.password = 'required';
    else if (missingPasswordRules(form.password).length > 0) errors.password = 'weakPassword';
    if (!form.repeatPassword) errors.repeatPassword = 'required';
    else if (form.repeatPassword !== form.password) errors.repeatPassword = 'mismatch';
    return errors;
}

export interface NewPasswordForm {
    password: string;
    repeatPassword: string;
}

/** Errors of a new password and its repetition (password reset and change). */
export function validateNewPassword(form: NewPasswordForm): Partial<Record<keyof NewPasswordForm, FieldError>> {
    const errors: Partial<Record<keyof NewPasswordForm, FieldError>> = {};
    if (!form.password) errors.password = 'required';
    else if (missingPasswordRules(form.password).length > 0) errors.password = 'weakPassword';
    if (!form.repeatPassword) errors.repeatPassword = 'required';
    else if (form.repeatPassword !== form.password) errors.repeatPassword = 'mismatch';
    return errors;
}

export function hasErrors(errors: object): boolean {
    return Object.keys(errors).length > 0;
}
