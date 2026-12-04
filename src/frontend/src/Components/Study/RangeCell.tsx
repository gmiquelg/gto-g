import clsx from 'clsx';
import { useState } from 'react';
import { useTranslation } from '@/Hooks/usePreferences';
import { sortByAction, totalFrequency, type ActionFrequency } from '@/Poker/RangeActions';
import { ACTION_BACKGROUNDS } from './ActionColors';
import EditModal from './EditModal';

const Tooltip = ({ actions }: { actions: readonly ActionFrequency[] }) => {
    const { t } = useTranslation();
    return (
        <div className="pointer-events-none absolute bottom-full left-1/2 z-20 mb-2 -translate-x-1/2 rounded-sm border border-line bg-overlay px-3 py-2 text-xs whitespace-nowrap shadow-sm">
            {actions.length === 0 ? (
                <span className="text-fg-faint">{t('study.noActions')}</span>
            ) : (
                actions.map((item) => (
                    <div key={item.action} className="flex items-center gap-2">
                        <div className={clsx('h-2 w-2 shrink-0 rounded-xs', ACTION_BACKGROUNDS[item.action])} />
                        <span className="text-fg-ghost">
                            {t('study.actionFrequency', {
                                action: t(`actions.${item.action}`),
                                frequency: item.frequency,
                            })}
                        </span>
                    </div>
                ))
            )}
        </div>
    );
};

/** Action segments of a cell, left to right in action order, proportional to their frequency. */
function segments(actions: readonly ActionFrequency[]) {
    const total = totalFrequency(actions);
    if (total <= 0) return [];
    let start = 0;
    return actions.map((item) => {
        const segment = { ...item, left: (start / total) * 100, width: (item.frequency / total) * 100 };
        start += item.frequency;
        return segment;
    });
}

interface RangeCellProps {
    handName: string;
    actions: readonly ActionFrequency[];
    onSave: (actions: ActionFrequency[]) => Promise<void>;
}

const RangeCell = ({ handName, actions, onSave }: RangeCellProps) => {
    const [hovered, setHovered] = useState(false);
    const [editing, setEditing] = useState(false);
    const sorted = sortByAction(actions);

    return (
        <>
            <div
                role="button"
                aria-label={handName}
                className="relative aspect-square w-full cursor-pointer overflow-hidden rounded-xs border border-line"
                onMouseEnter={() => setHovered(true)}
                onMouseLeave={() => setHovered(false)}
                onClick={() => setEditing(true)}
            >
                {sorted.length === 0 ? (
                    <div className="absolute inset-0 bg-field" />
                ) : (
                    segments(sorted).map((segment) => (
                        <div
                            key={segment.action}
                            data-testid={`segment-${segment.action}`}
                            className={clsx('absolute top-0 h-full', ACTION_BACKGROUNDS[segment.action])}
                            style={{ left: `${segment.left}%`, width: `${segment.width}%` }}
                        />
                    ))
                )}

                <div className="absolute inset-0 flex items-center justify-center">
                    <span
                        className={clsx(
                            'text-sm font-medium',
                            // White on the action colours; the theme's text colour on an empty cell.
                            sorted.length === 0 ? 'text-fg-strong' : 'text-white',
                        )}
                    >
                        {handName}
                    </span>
                </div>

                {hovered && (
                    <div className="absolute inset-0 z-10 flex items-start justify-center overflow-visible">
                        <Tooltip actions={sorted} />
                    </div>
                )}
            </div>

            {editing && (
                <EditModal
                    handName={handName}
                    actions={actions}
                    onClose={() => setEditing(false)}
                    onSave={async (newActions) => {
                        await onSave(newActions);
                        setEditing(false);
                    }}
                />
            )}
        </>
    );
};

export default RangeCell;
