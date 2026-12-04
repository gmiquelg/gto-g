import clsx from 'clsx';
import { missingPasswordRules, PASSWORD_RULES } from '@/Auth/Validation';
import { useTranslation } from '@/Hooks/usePreferences';
import { Icons } from '../Icons';

/** The password rule as a checklist that updates while the user types. */
const PasswordRules = ({ password }: { password: string }) => {
    const { t } = useTranslation();
    const missing = missingPasswordRules(password);
    const CheckIcon = Icons.check;
    const CircleIcon = Icons.circle;

    return (
        <div className="flex flex-col gap-1 text-xs select-none">
            <p className="text-fg-muted">{t('passwordRules.title')}</p>
            <ul className="flex flex-col gap-1">
                {PASSWORD_RULES.map((rule) => {
                    const met = !missing.includes(rule);
                    const RuleIcon = met ? CheckIcon : CircleIcon;
                    return (
                        <li
                            key={rule}
                            className={clsx('flex items-center gap-2', met ? 'text-success' : 'text-fg-muted')}
                        >
                            <RuleIcon aria-hidden className="size-[1em]" />
                            <span>{t(`passwordRules.${rule}`)}</span>
                            <span className="sr-only">({t(met ? 'passwordRules.met' : 'passwordRules.missing')})</span>
                        </li>
                    );
                })}
            </ul>
        </div>
    );
};

export default PasswordRules;
