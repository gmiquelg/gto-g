import clsx from 'clsx';
import { useId, useState } from 'react';
import { useTranslation } from '@/Hooks/usePreferences';
import { Icons } from '../Icons';

/** Shared show/hide state, so a password and its repetition are shown or hidden together. */
export interface PasswordReveal {
    shown: boolean;
    onToggle: () => void;
}

interface TextFieldProps {
    label: string;
    value: string;
    onChange: (value: string) => void;
    type?: 'text' | 'email' | 'password';
    autoComplete?: string;
    /** Translated message shown under the field. */
    error?: string;
    /** Translated help shown under the field when there is no error. */
    hint?: string;
    readOnly?: boolean;
    /** Password fields only: links this field's show/hide button to others. Without it the field has its own. */
    reveal?: PasswordReveal;
}

const TextField = ({
    label,
    value,
    onChange,
    type = 'text',
    autoComplete,
    error,
    hint,
    readOnly,
    reveal,
}: TextFieldProps) => {
    const { t } = useTranslation();
    const id = useId();
    const noteId = `${id}-note`;
    const note = error ?? hint;
    const [ownShown, setOwnShown] = useState(false);
    const isPassword = type === 'password';
    const shown = reveal?.shown ?? ownShown;
    const toggle = reveal?.onToggle ?? (() => setOwnShown((current) => !current));
    const RevealIcon = shown ? Icons.eyeOff : Icons.eye;

    return (
        <div className="flex flex-col gap-1">
            <label htmlFor={id} className="text-sm font-medium text-fg-muted select-none">
                {label}
            </label>
            <div className="relative">
                <input
                    id={id}
                    type={isPassword && shown ? 'text' : type}
                    value={value}
                    autoComplete={autoComplete}
                    readOnly={readOnly}
                    aria-invalid={error ? true : undefined}
                    aria-describedby={note ? noteId : undefined}
                    onChange={(event) => onChange(event.target.value)}
                    className={clsx(
                        'min-h-11 w-full rounded-[0.65rem] border px-3 py-2',
                        readOnly
                            ? 'border-line bg-raised text-fg-muted'
                            : 'border-line-strong bg-field text-fg-strong aria-invalid:border-danger',
                        isPassword && 'pr-12',
                    )}
                />
                {isPassword && (
                    <button
                        type="button"
                        aria-label={t(shown ? 'fields.hidePassword' : 'fields.showPassword')}
                        aria-pressed={shown}
                        title={t(shown ? 'fields.hidePassword' : 'fields.showPassword')}
                        onClick={toggle}
                        className="absolute inset-y-0 right-0 inline-flex w-11 items-center justify-center rounded-r-[0.65rem] text-fg-muted transition-colors hover:text-brand-fg"
                    >
                        <RevealIcon aria-hidden className="size-[1.1em]" />
                    </button>
                )}
            </div>
            {note && (
                <p id={noteId} className={error ? 'text-xs text-danger-hover' : 'text-xs text-fg-muted'}>
                    {note}
                </p>
            )}
        </div>
    );
};

export default TextField;
