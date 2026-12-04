import clsx from 'clsx';
import { Link, NavLink } from 'react-router';
import { useMainMenu } from '@/Hooks/useMainMenu';
import { useTranslation, type Translate } from '@/Hooks/usePreferences';
import { isTranslationKey } from '@/I18n/I18n';
import { menuIcon } from './Icons';
import LoadError from './LoadError';
import { LoadingArea, Skeleton } from './Skeleton';
import UserMenu from './UserMenu';

/** Menu names are translation keys; a plain name stored in the database is shown as it is. */
function menuName(t: Translate, name: string): string {
    return isTranslationKey(name) ? t(name) : name;
}

/** Logo in the top bar, shared with the pages used without an account. */
export const Logo = () => {
    const { t } = useTranslation();
    return (
        <Link to="/" className="text-xl font-medium tracking-[0.03em] whitespace-nowrap text-brand-fg">
            {t('app.name')}
        </Link>
    );
};

/** The navigation row: the same height and width while loading, loaded, or failed. */
const NAV_ROW_CLASS =
    'mx-auto flex min-h-12 w-full max-w-[var(--content-max-width)] min-w-max items-center gap-1 px-[var(--page-gutter)] lg:justify-center';

/** Placeholders for the menu items while they load. */
const MENU_SKELETON_COUNT = 3;

/** Top bar (logo and user menu) and, below it, the main navigation from the database. */
const HeaderMenu = () => {
    const menu = useMainMenu();
    const { t } = useTranslation();

    return (
        <header className="sticky top-0 z-30 bg-panel shadow-header">
            <div className="flex h-16 items-center justify-between gap-4 border-b border-line-header px-[var(--page-gutter)]">
                <Logo />
                <UserMenu />
            </div>
            <nav className="overflow-x-auto border-b border-line-header">
                {menu.status === 'ready' && (
                    <ul className={NAV_ROW_CLASS}>
                        {menu.data.map((item) => {
                            const ItemIcon = menuIcon(item.icon ?? '');
                            return (
                                <li key={item.id}>
                                    <NavLink
                                        to={item.route}
                                        end
                                        className={({ isActive }) =>
                                            clsx(
                                                'inline-flex min-h-10 items-center gap-2 rounded-lg px-3 text-sm font-medium whitespace-nowrap transition-colors hover:bg-raised hover:text-brand-fg',
                                                isActive ? 'bg-raised text-brand-fg' : 'text-fg-soft',
                                            )
                                        }
                                    >
                                        <ItemIcon aria-hidden className="size-[1em]" />
                                        {menuName(t, item.name)}
                                    </NavLink>
                                </li>
                            );
                        })}
                    </ul>
                )}
                {menu.status === 'error' && (
                    <div className={NAV_ROW_CLASS}>
                        <LoadError error={menu.error} onRetry={menu.retry} />
                    </div>
                )}
                {(menu.status === 'loading' || menu.status === 'idle') && (
                    <LoadingArea className={NAV_ROW_CLASS}>
                        {Array.from({ length: MENU_SKELETON_COUNT }, (_, index) => (
                            <Skeleton key={index} className="h-10 w-20 rounded-lg" />
                        ))}
                    </LoadingArea>
                )}
            </nav>
        </header>
    );
};

export default HeaderMenu;
