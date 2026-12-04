import { useTranslation } from '@/Hooks/usePreferences';

const PotDisplay = ({ pot }: { pot: number }) => {
    const { t } = useTranslation();
    return (
        <div className="absolute left-1/2 -translate-x-1/2 translate-y-[4rem] rounded-md border border-line bg-raised px-3 py-1 text-xs font-medium whitespace-nowrap text-brand-fg shadow-sm">
            {t('trainer.pot', { amount: pot })}
        </div>
    );
};

export default PotDisplay;
