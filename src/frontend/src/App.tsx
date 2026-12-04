import { lazy } from 'react';
import { BrowserRouter, Route, Routes } from 'react-router';
import { PublicOnly, RequireAuth } from '@/Components/RouteGuards';
import AuthLayout from '@/Layouts/AuthLayout';
import MainLayout from '@/Layouts/MainLayout';

// Each page is its own chunk, downloaded the first time it is opened; the layouts show a skeleton meanwhile.
const Login = lazy(() => import('@/Pages/Auth/Login'));
const SignUp = lazy(() => import('@/Pages/Auth/SignUp'));
const ForgotPassword = lazy(() => import('@/Pages/Auth/ForgotPassword'));
const Home = lazy(() => import('@/Pages/Home'));
const Train = lazy(() => import('@/Pages/Trainer/Train'));
const Study = lazy(() => import('@/Pages/Study/Study'));
const Profile = lazy(() => import('@/Pages/Account/Profile'));
const Settings = lazy(() => import('@/Pages/Account/Settings'));

/** Every page except login, signup and password reset needs a session. Paths must match the database menu routes. */
export const AppRoutes = () => (
    <Routes>
        <Route element={<PublicOnly />}>
            <Route element={<AuthLayout />}>
                <Route path="/login" element={<Login />} />
                <Route path="/signup" element={<SignUp />} />
                <Route path="/forgot-password" element={<ForgotPassword />} />
            </Route>
        </Route>
        <Route element={<RequireAuth />}>
            <Route element={<MainLayout />}>
                <Route path="/" element={<Home />} />
                <Route path="/trainer" element={<Train />} />
                <Route path="/study" element={<Study />} />
                <Route path="/profile" element={<Profile />} />
                <Route path="/settings" element={<Settings />} />
            </Route>
        </Route>
    </Routes>
);

const App = () => (
    <BrowserRouter>
        <AppRoutes />
    </BrowserRouter>
);

export default App;
