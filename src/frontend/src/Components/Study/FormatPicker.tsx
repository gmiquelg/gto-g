import type { Format } from '@/Api/FormatsApi';
import SegmentedControl from '@/Components/Form/SegmentedControl';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import { useTranslation } from '@/Hooks/usePreferences';
import { gameTypes, stackFormats, switchFormat, tableSizes } from '@/Pages/Study/FormatChoice';

interface FormatPickerProps {
    formats: readonly Format[];
    current: Format;
    onSelect: (format: Format) => void;
}

/** Game, table and stack depth. Formats without data yet are disabled and marked "soon". */
const FormatPicker = ({ formats, current, onSelect }: FormatPickerProps) => {
    const { t } = useTranslation();
    const select = (format: Format) => {
        if (format.code !== current.code) onSelect(format);
    };

    return (
        <div className="flex flex-wrap items-center gap-2">
            <SegmentedControl
                label={t('study.formats.game')}
                value={current.gameType}
                segments={gameTypes(formats).map((gameType) => ({
                    value: gameType,
                    label: t(`study.formats.${gameType}`),
                }))}
                onChange={(gameType) => select(switchFormat(formats, current, { gameType }))}
            />
            <SegmentedControl
                label={t('study.formats.table')}
                value={String(current.tableSize)}
                segments={tableSizes(formats, current.gameType).map((size) => ({
                    value: String(size),
                    label: t('study.formats.tableSize', { size }),
                }))}
                onChange={(size) => select(switchFormat(formats, current, { tableSize: Number(size) }))}
            />
            <SegmentedControl
                label={t('study.formats.stack')}
                value={current.code}
                segments={stackFormats(formats, current.gameType, current.tableSize).map((format) => ({
                    value: format.code,
                    label: t('study.formats.stackBb', { stack: format.stackBb }),
                    disabled: !format.available,
                    note: format.available ? undefined : t('study.formats.soon'),
                }))}
                onChange={(code) => {
                    const format = formats.find((item) => item.code === code);
                    if (format) select(format);
                }}
            />
        </div>
    );
};

export const FormatPickerSkeleton = () => (
    <LoadingArea className="flex flex-wrap items-center gap-2">
        <Skeleton className="h-9 w-44 rounded-[0.65rem]" />
        <Skeleton className="h-9 w-24 rounded-[0.65rem]" />
        <Skeleton className="h-9 w-28 rounded-[0.65rem]" />
    </LoadingArea>
);

export default FormatPicker;
