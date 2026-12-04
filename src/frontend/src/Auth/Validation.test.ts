import { describe, expect, it } from 'vitest';
import { isValidEmail, missingPasswordRules, validateNewPassword, validateSignUp } from './Validation';

describe('missingPasswordRules', () => {
    it('lists every rule the password does not meet', () => {
        expect(missingPasswordRules('')).toEqual(['length', 'uppercase', 'lowercase', 'number', 'special']);
        expect(missingPasswordRules('abcdefgh')).toEqual(['uppercase', 'number', 'special']);
        expect(missingPasswordRules('Abcdef1!')).toEqual([]);
        expect(missingPasswordRules('Ñandú#2026')).toEqual([]);
        expect(missingPasswordRules('Abc1!')).toEqual(['length']);
        expect(missingPasswordRules('Abcdefg1 ')).toEqual(['special']);
    });
});

describe('isValidEmail', () => {
    it('checks the basic shape', () => {
        expect(isValidEmail('miquel@example.com')).toBe(true);
        expect(isValidEmail(' miquel@example.com ')).toBe(true);
        expect(isValidEmail('miquel@example')).toBe(false);
        expect(isValidEmail('miquel example.com')).toBe(false);
        expect(isValidEmail('')).toBe(false);
    });
});

describe('validateSignUp', () => {
    it('reports each field', () => {
        expect(validateSignUp({ name: ' ', surname: '', email: 'x', password: 'weak', repeatPassword: '' })).toEqual({
            name: 'required',
            surname: 'required',
            email: 'invalidEmail',
            password: 'weakPassword',
            repeatPassword: 'required',
        });
        expect(
            validateSignUp({
                name: 'Ana',
                surname: 'Pi',
                email: 'ana@example.com',
                password: 'Poker#2026',
                repeatPassword: 'Poker#2025',
            }),
        ).toEqual({ repeatPassword: 'mismatch' });
    });

    it('accepts a complete form', () => {
        expect(
            validateSignUp({
                name: 'Ana',
                surname: 'Pi',
                email: 'ana@example.com',
                password: 'Poker#2026',
                repeatPassword: 'Poker#2026',
            }),
        ).toEqual({});
        expect(validateNewPassword({ password: 'Poker#2026', repeatPassword: 'Poker#2026' })).toEqual({});
    });
});
