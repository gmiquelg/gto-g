import { CARD_CLASS } from '@/Components/Form/Styles';
import PreferenceSwitches from '@/Components/PreferenceSwitches';
import { useTranslation } from '@/Hooks/usePreferences';
import MainLayout from '@/Layouts/MainLayout';

const Settings = () => {
    const { t } = useTranslation();
    return (
        <MainLayout title={t('settings.title')}>
            <section className={`max-w-xl ${CARD_CLASS}`}>
                <div>
                    <h2 className="text-xl font-medium text-fg-strong">{t('settings.appearance')}</h2>
                    <p className="text-sm text-fg-muted">{t('settings.applied')}</p>
                </div>
                <PreferenceSwitches />
            </section>
        </MainLayout>
    );
};

export default Settings;
