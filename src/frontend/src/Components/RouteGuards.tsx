import { Navigate, Outlet, useLocation } from 'react-router';
import { useAuth } from '@/Hooks/useAuth';
import { loginState, type LoginState } from './RouteState';

/** Pages for logged-in users only; anyone else goes to /login and comes back after logging in. */
export const RequireAuth = () => {
    const { user } = useAuth();
    const location = useLocation();
    if (!user) {
        const state: LoginState = { from: location.pathname + location.search };
        return <Navigate to="/login" replace state={state} />;
    }
    return <Outlet />;
};

/** Login, signup and password reset: a logged-in user goes to the page they asked for, or Home. */
export const PublicOnly = () => {
    const { user } = useAuth();
    const location = useLocation();
    if (user) return <Navigate to={loginState(location.state).from ?? '/'} replace />;
    return <Outlet />;
};
