import MainLayout from '@/Layouts/MainLayout';
import { useTranslation } from '@/Hooks/usePreferences';

const Home = () => {
    const { t } = useTranslation();
    return (
        <MainLayout title={t('home.title')}>
            <p className="leading-[1.6] text-fg-muted">{t('home.intro')}</p>
        </MainLayout>
    );
};

export default Home;
