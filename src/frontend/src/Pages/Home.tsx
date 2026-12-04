import GreyTitleLayout from '@/Layouts/GreyTitleLayout';
import MainLayout from '@/Layouts/MainLayout';
import PageLayout from '@/Layouts/PageLayout';

const Home = () => (
    <MainLayout title="Home">
        <div className="mb-10 flex w-full flex-col">
            <GreyTitleLayout title="Home" />
            <PageLayout>
                <div className="flex flex-col items-center">
                    <p className="text-gray-600">This is the Home component loaded dynamically inside MainLayout!</p>
                </div>
            </PageLayout>
        </div>
    </MainLayout>
);

export default Home;
