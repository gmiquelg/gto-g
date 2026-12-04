import { useState, type FormEvent } from 'react';
import { Link, useLocation } from 'react-router';
import FormMessage from '@/Components/Form/FormMessage';
import { LINK_CLASS } from '@/Components/Form/Styles';
import SubmitButton from '@/Components/Form/SubmitButton';
import TextField from '@/Components/Form/TextField';
import { loginState } from '@/Components/RouteState';
import { useAuth } from '@/Hooks/useAuth';
import { useTranslation } from '@/Hooks/usePreferences';
import AuthLayout from '@/Layouts/AuthLayout';

const Login = () => {
    const { logIn } = useAuth();
    const { t } = useTranslation();
    const { notice } = loginState(useLocation().state);
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [failed, setFailed] = useState(false);
    const [submitting, setSubmitting] = useState(false);

    const submit = async (event: FormEvent) => {
        event.preventDefault();
        setFailed(false);
        setSubmitting(true);
        try {
            // On success the route guard leaves this page.
            await logIn(email, password);
        } catch {
            // Never say why: wrong email and wrong password look the same.
            setFailed(true);
            setSubmitting(false);
        }
    };

    return (
        <AuthLayout title={t('auth.login.title')}>
            <form noValidate onSubmit={(event) => void submit(event)} className="flex flex-col gap-4">
                {notice && !failed && <FormMessage kind="success">{t(`auth.login.${notice}`)}</FormMessage>}
                {failed && <FormMessage kind="error">{t('auth.login.failed')}</FormMessage>}
                <TextField
                    label={t('fields.email')}
                    type="email"
                    autoComplete="email"
                    value={email}
                    onChange={setEmail}
                />
                <TextField
                    label={t('fields.password')}
                    type="password"
                    autoComplete="current-password"
                    value={password}
                    onChange={setPassword}
                />
                <Link to="/forgot-password" className={`self-end text-sm ${LINK_CLASS}`}>
                    {t('auth.login.forgotPassword')}
                </Link>
                <SubmitButton busy={submitting} label={t('auth.login.submit')} busyLabel={t('auth.login.submitting')} />
                <p className="text-center text-sm text-fg-muted">
                    {t('auth.login.noAccount')}{' '}
                    <Link to="/signup" className={LINK_CLASS}>
                        {t('auth.login.signUp')}
                    </Link>
                </p>
            </form>
        </AuthLayout>
    );
};

export default Login;
