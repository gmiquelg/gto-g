import { Page } from '@/Layouts/MainLayout';
import { useTranslation } from '@/Hooks/usePreferences';

const Home = () => {
    const { t } = useTranslation();
    return (
        <Page title={t('home.title')}>
            <p className="leading-[1.6] text-fg-muted">{t('home.intro')}</p>
        </Page>
    );
};

export default Home;
