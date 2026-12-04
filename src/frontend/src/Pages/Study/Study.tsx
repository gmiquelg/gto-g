import type { ReactNode } from 'react';
import type { Range } from '@/Api/StudyApi';
import LoadError from '@/Components/LoadError';
import { LoadingArea, Skeleton } from '@/Components/Skeleton';
import RangeGrid, { RangeGridSkeleton } from '@/Components/Study/RangeGrid';
import SelectButton from '@/Components/Study/SelectButton';
import { useTranslation } from '@/Hooks/usePreferences';
import { useRangeEditor } from '@/Hooks/useRangeEditor';
import type { Request } from '@/Hooks/useRequest';
import { Page } from '@/Layouts/MainLayout';

const Divider = () => <div className="my-1 border-t border-line" />;

/** Placeholders while the buttons load: the six positions, or the ranges of one. */
const POSITION_SKELETONS = 6;
const RANGE_SKELETONS = 1;

function rangeLabel(range: Range): string {
    return range.situationType === 'RFI' ? 'RFI' : `${range.description}`;
}

interface ButtonRowProps<T> {
    request: Request<T[]>;
    skeletons: number;
    /** Shown when the list loaded empty. */
    empty?: string;
    children: (items: T[]) => ReactNode;
}

/** A row of selection buttons with its loading, error and empty states. */
function ButtonRow<T>({ request, skeletons, empty, children }: ButtonRowProps<T>) {
    if (request.status === 'error') return <LoadError error={request.error} onRetry={request.retry} />;
    if (request.status === 'ready') {
        if (request.data.length === 0 && empty) return <p className="py-2.5 text-sm text-fg-muted">{empty}</p>;
        return <div className="flex flex-wrap gap-2">{children(request.data)}</div>;
    }
    return (
        <LoadingArea className="flex flex-wrap gap-2">
            {Array.from({ length: skeletons }, (_, index) => (
                <Skeleton key={index} className="h-10 w-14 rounded-lg" />
            ))}
        </LoadingArea>
    );
}

const Study = () => {
    const editor = useRangeEditor();
    const { t } = useTranslation();
    const { rangeActions } = editor;

    return (
        <Page title={t('study.title')}>
            <div className="flex flex-col gap-2">
                <Divider />

                <ButtonRow request={editor.positions} skeletons={POSITION_SKELETONS}>
                    {(positions) =>
                        positions.map((position) => (
                            <SelectButton
                                key={position.id}
                                selected={editor.selectedPosition?.id === position.id}
                                onClick={() => editor.selectPosition(position)}
                            >
                                {position.name}
                            </SelectButton>
                        ))
                    }
                </ButtonRow>

                <Divider />

                {editor.selectedPosition && (
                    <>
                        <ButtonRow request={editor.ranges} skeletons={RANGE_SKELETONS} empty={t('study.noRanges')}>
                            {(ranges) =>
                                ranges.map((range) => (
                                    <SelectButton
                                        key={range.id}
                                        selected={editor.selectedRange?.id === range.id}
                                        onClick={() => editor.selectRange(range)}
                                    >
                                        {rangeLabel(range)}
                                    </SelectButton>
                                ))
                            }
                        </ButtonRow>
                        <Divider />
                    </>
                )}

                {editor.selectedRange && (
                    <div className="mt-2">
                        {rangeActions.status === 'ready' && (
                            <RangeGrid rangeActions={rangeActions.data} onSaveHand={editor.saveHand} />
                        )}
                        {rangeActions.status === 'error' && (
                            <LoadError error={rangeActions.error} onRetry={rangeActions.retry} />
                        )}
                        {rangeActions.status === 'loading' && <RangeGridSkeleton />}
                    </div>
                )}
            </div>
        </Page>
    );
};

export default Study;
