import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { hasErrors, isValidEmail, validateNewPassword, type FieldError } from '@/Auth/Validation';
import FormMessage from '@/Components/Form/FormMessage';
import PasswordRules from '@/Components/Form/PasswordRules';
import { LINK_CLASS } from '@/Components/Form/Styles';
import SubmitButton from '@/Components/Form/SubmitButton';
import TextField from '@/Components/Form/TextField';
import type { LoginState } from '@/Components/RouteState';
import { useAuth } from '@/Hooks/useAuth';
import { useTranslation } from '@/Hooks/usePreferences';
import AuthLayout from '@/Layouts/AuthLayout';

interface ResetForm {
    email: string;
    password: string;
    repeatPassword: string;
}

function validate(form: ResetForm): Partial<Record<keyof ResetForm, FieldError>> {
    const errors: Partial<Record<keyof ResetForm, FieldError>> = validateNewPassword(form);
    if (!form.email.trim()) errors.email = 'required';
    else if (!isValidEmail(form.email)) errors.email = 'invalidEmail';
    return errors;
}

/** Local stand-in for the email reset flow (see the notice shown on the page). */
const ForgotPassword = () => {
    const { resetPassword } = useAuth();
    const { t } = useTranslation();
    const navigate = useNavigate();
    const [form, setForm] = useState<ResetForm>({ email: '', password: '', repeatPassword: '' });
    const [submitted, setSubmitted] = useState(false);
    const [failed, setFailed] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    // The new password and its repetition are shown or hidden together.
    const [passwordsShown, setPasswordsShown] = useState(false);
    const passwordReveal = { shown: passwordsShown, onToggle: () => setPasswordsShown((shown) => !shown) };

    const errors = submitted ? validate(form) : {};
    const field = (name: keyof ResetForm) => ({
        value: form[name],
        error: errors[name] ? t(`validation.${errors[name]}`) : undefined,
        onChange: (value: string) => setForm((current) => ({ ...current, [name]: value })),
    });

    const submit = async (event: FormEvent) => {
        event.preventDefault();
        setSubmitted(true);
        setFailed(false);
        if (hasErrors(validate(form))) return;
        setSubmitting(true);
        try {
            await resetPassword(form.email, form.password);
            const state: LoginState = { notice: 'passwordReset' };
            navigate('/login', { state });
        } catch {
            // Same message whatever went wrong, as on the login page.
            setFailed(true);
            setSubmitting(false);
        }
    };

    return (
        <AuthLayout title={t('auth.forgotPassword.title')}>
            <form noValidate onSubmit={(event) => void submit(event)} className="flex flex-col gap-4">
                <p className="rounded-md border border-line bg-raised px-3 py-2 text-sm text-fg-soft">
                    {t('auth.forgotPassword.localNotice')}
                </p>
                {failed && <FormMessage kind="error">{t('auth.forgotPassword.failed')}</FormMessage>}
                <TextField label={t('fields.email')} type="email" autoComplete="email" {...field('email')} />
                <TextField
                    label={t('fields.newPassword')}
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
                    label={t('auth.forgotPassword.submit')}
                    busyLabel={t('auth.forgotPassword.submitting')}
                />
                <Link to="/login" className={`text-center text-sm ${LINK_CLASS}`}>
                    {t('auth.forgotPassword.backToLogin')}
                </Link>
            </form>
        </AuthLayout>
    );
};

export default ForgotPassword;
