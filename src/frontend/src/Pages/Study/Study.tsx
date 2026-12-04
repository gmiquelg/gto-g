import RangeGrid from '@/Components/Study/RangeGrid';
import SelectButton from '@/Components/Study/SelectButton';
import { useTranslation } from '@/Hooks/usePreferences';
import { useRangeEditor } from '@/Hooks/useRangeEditor';
import MainLayout from '@/Layouts/MainLayout';
import type { Range } from '@/Api/StudyApi';

const Divider = () => <div className="my-1 border-t border-line" />;

function rangeLabel(range: Range): string {
    return range.situationType === 'RFI' ? 'RFI' : `${range.description}`;
}

const Study = () => {
    const editor = useRangeEditor();
    const { t } = useTranslation();

    return (
        <MainLayout title={t('study.title')}>
            <div className="flex flex-col gap-2">
                <Divider />

                <div className="flex gap-2">
                    {editor.positions.map((position) => (
                        <SelectButton
                            key={position.id}
                            selected={editor.selectedPosition?.id === position.id}
                            onClick={() => editor.selectPosition(position)}
                        >
                            {position.name}
                        </SelectButton>
                    ))}
                </div>

                <Divider />

                {editor.selectedPosition && editor.ranges.length > 0 && (
                    <div className="flex flex-col gap-2">
                        <div className="flex gap-2">
                            {editor.ranges.map((range) => (
                                <SelectButton
                                    key={range.id}
                                    selected={editor.selectedRange?.id === range.id}
                                    onClick={() => editor.selectRange(range)}
                                >
                                    {rangeLabel(range)}
                                </SelectButton>
                            ))}
                        </div>
                        <Divider />
                    </div>
                )}

                {editor.selectedRange && (
                    <div className="mt-2">
                        <RangeGrid rangeActions={editor.rangeActions} onSaveHand={editor.saveHand} />
                    </div>
                )}
            </div>
        </MainLayout>
    );
};

export default Study;
