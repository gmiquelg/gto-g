import clsx from 'clsx';
import type { Icon } from '../Icons';

export interface Segment<T extends string> {
    value: T;
    label: string;
    icon?: Icon;
    /** Show only the icon; the label stays as the accessible name. */
    iconOnly?: boolean;
    disabled?: boolean;
    /** A short note after the label, such as why the segment is disabled. */
    note?: string;
}

interface SegmentedControlProps<T extends string> {
    label: string;
    segments: readonly Segment<T>[];
    value: T;
    onChange: (value: T) => void;
    size?: 'small' | 'normal';
}

/** The label alone when only the icon shows; label and note together when there is a note. */
function accessibleName<T extends string>(segment: Segment<T>): string | undefined {
    if (segment.note) return `${segment.label} (${segment.note})`;
    return segment.iconOnly ? segment.label : undefined;
}

/** A row of toggle buttons with one selected, as used for the theme and the language. */
const SegmentedControl = <T extends string>({
    label,
    segments,
    value,
    onChange,
    size = 'normal',
}: SegmentedControlProps<T>) => (
    <div
        role="group"
        aria-label={label}
        className="flex w-fit flex-wrap rounded-[0.65rem] border border-line bg-field p-0.5"
    >
        {segments.map((segment) => {
            const SegmentIcon = segment.icon;
            const selected = segment.value === value;
            return (
                <button
                    key={segment.value}
                    type="button"
                    aria-pressed={selected}
                    disabled={segment.disabled}
                    aria-label={accessibleName(segment)}
                    title={segment.iconOnly ? segment.label : undefined}
                    onClick={() => onChange(segment.value)}
                    className={clsx(
                        'flex items-center gap-2 rounded-[0.5rem] font-medium transition-colors',
                        size === 'small' ? 'px-2 py-1 text-xs' : 'px-4 py-1.5 text-sm',
                        selected ? 'bg-brand text-on-brand shadow-sm' : 'text-fg-muted enabled:hover:text-fg',
                        'disabled:cursor-not-allowed disabled:opacity-50',
                    )}
                >
                    {SegmentIcon && <SegmentIcon aria-hidden className="size-[1.1em]" />}
                    {!segment.iconOnly && segment.label}
                    {segment.note && <span className="text-[0.7em] font-normal uppercase">{segment.note}</span>}
                </button>
            );
        })}
    </div>
);

export default SegmentedControl;
