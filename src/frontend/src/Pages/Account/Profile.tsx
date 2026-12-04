import { useState, type FormEvent } from 'react';
import { AuthError } from '@/Auth/AuthService';
import { hasErrors, validateNewPassword, type FieldError } from '@/Auth/Validation';
import FormMessage from '@/Components/Form/FormMessage';
import PasswordRules from '@/Components/Form/PasswordRules';
import { CARD_CLASS } from '@/Components/Form/Styles';
import SubmitButton from '@/Components/Form/SubmitButton';
import TextField from '@/Components/Form/TextField';
import { useAuth, useUser } from '@/Hooks/useAuth';
import { useTranslation } from '@/Hooks/usePreferences';
import MainLayout from '@/Layouts/MainLayout';

type Status = 'idle' | 'busy' | 'done' | 'failed';

/** Name and surname; the email is shown but cannot change. */
const DetailsForm = () => {
    const user = useUser();
    const { updateProfile } = useAuth();
    const { t, language } = useTranslation();
    const [name, setName] = useState(user.name);
    const [surname, setSurname] = useState(user.surname);
    const [submitted, setSubmitted] = useState(false);
    const [status, setStatus] = useState<Status>('idle');

    const required = (value: string) => (submitted && !value.trim() ? t('validation.required') : undefined);
    const memberSince = new Intl.DateTimeFormat(language, { dateStyle: 'long' }).format(new Date(user.createdAt));

    const submit = async (event: FormEvent) => {
        event.preventDefault();
        setSubmitted(true);
        if (!name.trim() || !surname.trim()) return;
        setStatus('busy');
        try {
            await updateProfile({ name, surname });
            setStatus('done');
        } catch {
            setStatus('failed');
        }
    };

    const edit = (setter: (value: string) => void) => (value: string) => {
        setStatus('idle');
        setter(value);
    };

    return (
        <form noValidate onSubmit={(event) => void submit(event)} className={CARD_CLASS}>
            <div>
                <h2 className="text-xl font-medium text-fg-strong">{t('profile.details')}</h2>
                <p className="text-sm text-fg-muted">{t('profile.memberSince', { date: memberSince })}</p>
            </div>
            {status === 'done' && <FormMessage kind="success">{t('profile.saved')}</FormMessage>}
            {status === 'failed' && <FormMessage kind="error">{t('validation.unexpected')}</FormMessage>}
            <TextField
                label={t('fields.name')}
                autoComplete="given-name"
                value={name}
                error={required(name)}
                onChange={edit(setName)}
            />
            <TextField
                label={t('fields.surname')}
                autoComplete="family-name"
                value={surname}
                error={required(surname)}
                onChange={edit(setSurname)}
            />
            <TextField
                label={t('fields.email')}
                type="email"
                value={user.email}
                readOnly
                hint={t('profile.emailLocked')}
                onChange={() => {}}
            />
            <SubmitButton busy={status === 'busy'} label={t('profile.save')} busyLabel={t('profile.saving')} />
        </form>
    );
};

interface PasswordForm {
    currentPassword: string;
    password: string;
    repeatPassword: string;
}

const EMPTY_PASSWORDS: PasswordForm = { currentPassword: '', password: '', repeatPassword: '' };

function validatePasswords(form: PasswordForm): Partial<Record<keyof PasswordForm, FieldError>> {
    const errors: Partial<Record<keyof PasswordForm, FieldError>> = validateNewPassword(form);
    if (!form.currentPassword) errors.currentPassword = 'required';
    return errors;
}

const PasswordChangeForm = () => {
    const { changePassword } = useAuth();
    const { t } = useTranslation();
    const [form, setForm] = useState(EMPTY_PASSWORDS);
    const [submitted, setSubmitted] = useState(false);
    const [wrongPassword, setWrongPassword] = useState(false);
    const [status, setStatus] = useState<Status>('idle');
    // The new password and its repetition are shown or hidden together.
    const [passwordsShown, setPasswordsShown] = useState(false);
    const passwordReveal = { shown: passwordsShown, onToggle: () => setPasswordsShown((shown) => !shown) };

    const errors = submitted ? validatePasswords(form) : {};
    if (wrongPassword && !errors.currentPassword) errors.currentPassword = 'wrongPassword';
    const field = (name: keyof PasswordForm) => ({
        value: form[name],
        error: errors[name] ? t(`validation.${errors[name]}`) : undefined,
        onChange: (value: string) => {
            if (name === 'currentPassword') setWrongPassword(false);
            setStatus('idle');
            setForm((current) => ({ ...current, [name]: value }));
        },
    });

    const submit = async (event: FormEvent) => {
        event.preventDefault();
        setSubmitted(true);
        if (hasErrors(validatePasswords(form))) return;
        setStatus('busy');
        try {
            await changePassword(form.currentPassword, form.password);
            setForm(EMPTY_PASSWORDS);
            setSubmitted(false);
            setStatus('done');
        } catch (error) {
            if (error instanceof AuthError && error.code === 'wrongPassword') {
                setWrongPassword(true);
                setStatus('idle');
            } else {
                setStatus('failed');
            }
        }
    };

    return (
        <form noValidate onSubmit={(event) => void submit(event)} className={CARD_CLASS}>
            <h2 className="text-xl font-medium text-fg-strong">{t('profile.password')}</h2>
            {status === 'done' && <FormMessage kind="success">{t('profile.passwordChanged')}</FormMessage>}
            {status === 'failed' && <FormMessage kind="error">{t('validation.unexpected')}</FormMessage>}
            <TextField
                label={t('fields.currentPassword')}
                type="password"
                autoComplete="current-password"
                {...field('currentPassword')}
            />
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
                busy={status === 'busy'}
                label={t('profile.changePassword')}
                busyLabel={t('profile.changing')}
            />
        </form>
    );
};

const Profile = () => {
    const { t } = useTranslation();
    return (
        <MainLayout title={t('profile.title')}>
            <div className="grid items-start gap-6 lg:grid-cols-2">
                <DetailsForm />
                <PasswordChangeForm />
            </div>
        </MainLayout>
    );
};

export default Profile;
