import { BrowserRouter, Route, Routes } from 'react-router';
import { PublicOnly, RequireAuth } from '@/Components/RouteGuards';
import Profile from '@/Pages/Account/Profile';
import Settings from '@/Pages/Account/Settings';
import ForgotPassword from '@/Pages/Auth/ForgotPassword';
import Login from '@/Pages/Auth/Login';
import SignUp from '@/Pages/Auth/SignUp';
import Home from '@/Pages/Home';
import Study from '@/Pages/Study/Study';
import Train from '@/Pages/Trainer/Train';

/** Every page except login, signup and password reset needs a session. Paths must match the database menu routes. */
export const AppRoutes = () => (
    <Routes>
        <Route element={<PublicOnly />}>
            <Route path="/login" element={<Login />} />
            <Route path="/signup" element={<SignUp />} />
            <Route path="/forgot-password" element={<ForgotPassword />} />
        </Route>
        <Route element={<RequireAuth />}>
            <Route path="/" element={<Home />} />
            <Route path="/trainer" element={<Train />} />
            <Route path="/study" element={<Study />} />
            <Route path="/profile" element={<Profile />} />
            <Route path="/settings" element={<Settings />} />
        </Route>
    </Routes>
);

const App = () => (
    <BrowserRouter>
        <AppRoutes />
    </BrowserRouter>
);

export default App;
