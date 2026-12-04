import clsx from 'clsx';
import { useState } from 'react';
import {
    ACTIONS,
    formTotal,
    REQUIRED_TOTAL,
    validateFrequencyForm,
    type ActionFrequency,
    type FrequencyForm,
} from '@/Poker/RangeActions';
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

const EditModal = ({ handName, actions, onClose, onSave }: EditModalProps) => {
    const [form, setForm] = useState<FrequencyForm>(() => toForm(actions));
    const [error, setError] = useState<string | null>(null);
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
            setError(`Save failed: ${saveError instanceof Error ? saveError.message : String(saveError)}`);
            setSaving(false);
        }
    };

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60" onClick={onClose}>
            <div
                role="dialog"
                aria-label={handName}
                className="flex w-72 flex-col gap-4 rounded-lg border border-neutral-700 bg-neutral-900 p-6"
                onClick={(event) => event.stopPropagation()}
            >
                <div className="flex items-center justify-between">
                    <span className="text-lg font-bold text-white">{handName}</span>
                    <button
                        type="button"
                        aria-label="Close"
                        onClick={onClose}
                        className="text-xl leading-none text-neutral-500 hover:text-white"
                    >
                        ×
                    </button>
                </div>

                {ACTIONS.map((action) => (
                    <div key={action} className="flex items-center gap-3">
                        <div className={clsx('h-3 w-3 shrink-0 rounded-xs', ACTION_BACKGROUNDS[action])} />
                        <span className="w-14 text-sm text-neutral-400 capitalize">{action}</span>
                        <input
                            type="number"
                            aria-label={action}
                            min="0"
                            max="100"
                            placeholder="—"
                            value={form[action]}
                            onChange={(event) => {
                                setError(null);
                                setForm((current) => ({ ...current, [action]: event.target.value }));
                            }}
                            className="flex-1 rounded-sm border border-neutral-600 bg-neutral-800 px-2 py-1 text-sm text-white focus:border-neutral-400 focus:outline-hidden"
                        />
                        <span className="text-sm text-neutral-500">%</span>
                    </div>
                ))}

                <div className="flex items-center justify-between text-xs">
                    <span className={total === REQUIRED_TOTAL ? 'text-success' : 'text-neutral-500'}>
                        Total: {total}%
                    </span>
                    {error && <span className="text-danger-hover">{error}</span>}
                </div>

                <div className="flex gap-2">
                    <button
                        type="button"
                        onClick={onClose}
                        className="flex-1 rounded-sm bg-neutral-700 px-3 py-2 text-sm text-neutral-300 hover:bg-neutral-600"
                    >
                        Cancel
                    </button>
                    <button
                        type="button"
                        onClick={() => void handleSave()}
                        disabled={saving || total !== REQUIRED_TOTAL}
                        className="flex-1 rounded-sm bg-neutral-300 px-3 py-2 text-sm font-semibold text-neutral-900 hover:bg-white disabled:cursor-not-allowed disabled:opacity-40"
                    >
                        {saving ? 'Saving...' : 'Save'}
                    </button>
                </div>
            </div>
        </div>
    );
};

export default EditModal;
