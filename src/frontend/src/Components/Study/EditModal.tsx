import clsx from 'clsx';
import { useState } from 'react';
import { useTranslation, type Translate } from '@/Hooks/usePreferences';
import {
    ACTIONS,
    formTotal,
    REQUIRED_TOTAL,
    validateFrequencyForm,
    type ActionFrequency,
    type FormError,
    type FrequencyForm,
} from '@/Poker/RangeActions';
import { Icons } from '../Icons';
import { ACTION_BACKGROUNDS } from './ActionColors';

interface EditModalProps {
    handName: string;
    actions: readonly ActionFrequency[];
    onClose: () => void;
    /** Saves the actions; rejects with the error to show. */
    onSave: (actions: ActionFrequency[]) => Promise<void>;
}

function toForm(actions: readonly ActionFrequency[]): FrequencyForm {
    const valueOf = (action: string) => {
        const found = actions.find((item) => item.action === action);
        return found ? String(found.frequency) : '';
    };
    return { raise: valueOf('raise'), call: valueOf('call'), fold: valueOf('fold') };
}

type EditError = FormError | { kind: 'save'; reason: string };

function errorMessage(t: Translate, error: EditError): string {
    switch (error.kind) {
        case 'empty':
            return t('study.errors.empty');
        case 'total':
            return t('study.errors.total', { total: error.total });
        case 'save':
            return t('study.errors.saveFailed', { reason: error.reason });
    }
}

const EditModal = ({ handName, actions, onClose, onSave }: EditModalProps) => {
    const CloseIcon = Icons.close;
    const { t } = useTranslation();
    const [form, setForm] = useState<FrequencyForm>(() => toForm(actions));
    const [error, setError] = useState<EditError | null>(null);
    const [saving, setSaving] = useState(false);
    const total = formTotal(form);

    const handleSave = async () => {
        const validation = validateFrequencyForm(form);
        if (!validation.ok) {
            setError(validation.error);
            return;
        }
        setSaving(true);
        try {
            await onSave(validation.actions);
        } catch (saveError) {
            setError({ kind: 'save', reason: saveError instanceof Error ? saveError.message : String(saveError) });
            setSaving(false);
        }
    };

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60" onClick={onClose}>
            <div
                role="dialog"
                aria-label={handName}
                className="flex w-80 flex-col gap-4 rounded-2xl border border-line bg-overlay p-6 shadow-dialog"
                onClick={(event) => event.stopPropagation()}
            >
                <div className="flex items-center justify-between">
                    <span className="text-lg font-medium text-fg-strong">{handName}</span>
                    <button
                        type="button"
                        aria-label={t('common.close')}
                        onClick={onClose}
                        className="inline-flex size-9 items-center justify-center rounded-lg text-fg-muted transition-colors hover:bg-raised hover:text-fg-strong"
                    >
                        <CloseIcon aria-hidden className="size-[1.1em]" />
                    </button>
                </div>

                {ACTIONS.map((action) => (
                    <div key={action} className="flex items-center gap-3">
                        <div className={clsx('h-3 w-3 shrink-0 rounded-xs', ACTION_BACKGROUNDS[action])} />
                        <span className="w-20 text-sm text-fg-muted">{t(`actions.${action}`)}</span>
                        <input
                            type="number"
                            aria-label={t(`actions.${action}`)}
                            min="0"
                            max="100"
                            placeholder="—"
                            value={form[action]}
                            onChange={(event) => {
                                setError(null);
                                setForm((current) => ({ ...current, [action]: event.target.value }));
                            }}
                            className="min-h-10 min-w-0 flex-1 rounded-[0.55rem] border border-line-strong bg-field px-3 text-sm text-fg-strong"
                        />
                        <span className="text-sm text-fg-muted">%</span>
                    </div>
                ))}

                <div className="flex items-center justify-between text-xs">
                    <span className={total === REQUIRED_TOTAL ? 'text-success' : 'text-fg-muted'}>
                        {t('study.total', { total })}
                    </span>
                    {error && <span className="text-danger-hover">{errorMessage(t, error)}</span>}
                </div>

                <div className="flex gap-2">
                    <button
                        type="button"
                        onClick={onClose}
                        className="min-h-11 flex-1 rounded-[0.65rem] border border-line bg-panel px-3 text-sm font-medium text-fg transition-colors hover:bg-raised"
                    >
                        {t('common.cancel')}
                    </button>
                    <button
                        type="button"
                        onClick={() => void handleSave()}
                        disabled={saving || total !== REQUIRED_TOTAL}
                        className="min-h-11 flex-1 rounded-[0.65rem] bg-brand px-3 text-sm font-medium text-on-brand transition-colors hover:bg-brand-hover disabled:cursor-not-allowed disabled:opacity-40"
                    >
                        {saving ? t('common.saving') : t('common.save')}
                    </button>
                </div>
            </div>
        </div>
    );
};

export default EditModal;
