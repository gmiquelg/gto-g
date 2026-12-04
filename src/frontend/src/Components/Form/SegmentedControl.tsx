import clsx from 'clsx';
import type { Icon } from '../Icons';

export interface Segment<T extends string> {
    value: T;
    label: string;
    icon?: Icon;
    /** Show only the icon; the label stays as the accessible name. */
    iconOnly?: boolean;
}

interface SegmentedControlProps<T extends string> {
    label: string;
    segments: readonly Segment<T>[];
    value: T;
    onChange: (value: T) => void;
    size?: 'small' | 'normal';
}

/** A row of toggle buttons with one selected, as used for the theme and the language. */
const SegmentedControl = <T extends string>({
    label,
    segments,
    value,
    onChange,
    size = 'normal',
}: SegmentedControlProps<T>) => (
    <div role="group" aria-label={label} className="flex w-fit rounded-[0.65rem] border border-line bg-field p-0.5">
        {segments.map((segment) => {
            const SegmentIcon = segment.icon;
            const selected = segment.value === value;
            return (
                <button
                    key={segment.value}
                    type="button"
                    aria-pressed={selected}
                    aria-label={segment.iconOnly ? segment.label : undefined}
                    title={segment.iconOnly ? segment.label : undefined}
                    onClick={() => onChange(segment.value)}
                    className={clsx(
                        'flex items-center gap-2 rounded-[0.5rem] font-medium transition-colors',
                        size === 'small' ? 'px-2 py-1 text-xs' : 'px-4 py-1.5 text-sm',
                        selected ? 'bg-brand text-on-brand shadow-sm' : 'text-fg-muted hover:text-fg',
                    )}
                >
                    {SegmentIcon && <SegmentIcon aria-hidden className="size-[1.1em]" />}
                    {!segment.iconOnly && segment.label}
                </button>
            );
        })}
    </div>
);

export default SegmentedControl;
