import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { AuthError } from '@/Auth/AuthService';
import { hasErrors, validateSignUp, type SignUpErrors, type SignUpForm } from '@/Auth/Validation';
import FormMessage from '@/Components/Form/FormMessage';
import PasswordRules from '@/Components/Form/PasswordRules';
import { LINK_CLASS } from '@/Components/Form/Styles';
import SubmitButton from '@/Components/Form/SubmitButton';
import TextField from '@/Components/Form/TextField';
import type { LoginState } from '@/Components/RouteState';
import { useAuth } from '@/Hooks/useAuth';
import { useTranslation } from '@/Hooks/usePreferences';
import AuthLayout from '@/Layouts/AuthLayout';

const EMPTY: SignUpForm = { name: '', surname: '', email: '', password: '', repeatPassword: '' };

const SignUp = () => {
    const { signUp } = useAuth();
    const { t } = useTranslation();
    const navigate = useNavigate();
    const [form, setForm] = useState(EMPTY);
    const [submitted, setSubmitted] = useState(false);
    const [emailTaken, setEmailTaken] = useState(false);
    const [unexpected, setUnexpected] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    // The new password and its repetition are shown or hidden together.
    const [passwordsShown, setPasswordsShown] = useState(false);
    const passwordReveal = { shown: passwordsShown, onToggle: () => setPasswordsShown((shown) => !shown) };

    // Errors show after the first submit, then update while the user corrects them.
    const errors: SignUpErrors = submitted ? validateSignUp(form) : {};
    if (emailTaken && !errors.email) errors.email = 'emailTaken';
    const errorOf = (field: keyof SignUpForm) => (errors[field] ? t(`validation.${errors[field]}`) : undefined);

    const field = (name: keyof SignUpForm) => ({
        value: form[name],
        error: errorOf(name),
        onChange: (value: string) => {
            if (name === 'email') setEmailTaken(false);
            setForm((current) => ({ ...current, [name]: value }));
        },
    });

    const submit = async (event: FormEvent) => {
        event.preventDefault();
        setSubmitted(true);
        setUnexpected(false);
        if (hasErrors(validateSignUp(form))) return;
        setSubmitting(true);
        try {
            await signUp(form);
            const state: LoginState = { notice: 'accountCreated' };
            navigate('/login', { state });
        } catch (error) {
            if (error instanceof AuthError && error.code === 'emailTaken') setEmailTaken(true);
            else setUnexpected(true);
            setSubmitting(false);
        }
    };

    return (
        <AuthLayout title={t('auth.signUp.title')}>
            <form noValidate onSubmit={(event) => void submit(event)} className="flex flex-col gap-4">
                {unexpected && <FormMessage kind="error">{t('validation.unexpected')}</FormMessage>}
                <div className="grid gap-4 sm:grid-cols-2">
                    <TextField label={t('fields.name')} autoComplete="given-name" {...field('name')} />
                    <TextField label={t('fields.surname')} autoComplete="family-name" {...field('surname')} />
                </div>
                <TextField label={t('fields.email')} type="email" autoComplete="email" {...field('email')} />
                <TextField
                    label={t('fields.password')}
                    type="password"
                    autoComplete="new-password"
                    reveal={passwordReveal}
                    {...field('password')}
                />
                <PasswordRules password={form.password} />
                <TextField
                    label={t('fields.repeatPassword')}
                    type="password"
                    autoComplete="new-password"
                    reveal={passwordReveal}
                    {...field('repeatPassword')}
                />
                <SubmitButton
                    busy={submitting}
                    label={t('auth.signUp.submit')}
                    busyLabel={t('auth.signUp.submitting')}
                />
                <p className="text-center text-sm text-fg-muted">
                    {t('auth.signUp.haveAccount')}{' '}
                    <Link to="/login" className={LINK_CLASS}>
                        {t('auth.signUp.logIn')}
                    </Link>
                </p>
            </form>
        </AuthLayout>
    );
};

export default SignUp;
