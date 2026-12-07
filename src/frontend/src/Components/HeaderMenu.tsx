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

/** The menu area: the same height while loading, loaded, or failed, so the header never changes height. */
const MENU_AREA_CLASS = 'flex h-full items-center gap-1';

/** Placeholders for the menu items while they load. */
const MENU_SKELETON_COUNT = 3;

/**
 * The header of the pages behind the login, in one row: logo on the left, the main navigation from the database in
 * the centre and the user menu on the right. Below `sm` the menu items show only their icon.
 */
const HeaderMenu = () => {
    const menu = useMainMenu();
    const { t } = useTranslation();

    return (
        <header className="sticky top-0 z-30 bg-panel shadow-header">
            <div className="grid h-12 grid-cols-[1fr_auto_1fr] items-center gap-3 border-b border-line-header px-[var(--page-gutter)]">
                <div className="justify-self-start">
                    <Logo />
                </div>
                <nav className="h-full">
                    {menu.status === 'ready' && (
                        <ul className={MENU_AREA_CLASS}>
                            {menu.data.map((item) => {
                                const ItemIcon = menuIcon(item.icon ?? '');
                                const name = menuName(t, item.name);
                                return (
                                    <li key={item.id}>
                                        <NavLink
                                            to={item.route}
                                            end
                                            aria-label={name}
                                            title={name}
                                            className={({ isActive }) =>
                                                clsx(
                                                    'inline-flex min-h-9 items-center gap-2 rounded-lg px-2.5 text-sm font-medium whitespace-nowrap transition-colors hover:bg-raised hover:text-brand-fg sm:px-3',
                                                    isActive ? 'bg-raised text-brand-fg' : 'text-fg-soft',
                                                )
                                            }
                                        >
                                            <ItemIcon aria-hidden className="size-4 sm:size-[1em]" />
                                            <span className="hidden sm:inline">{name}</span>
                                        </NavLink>
                                    </li>
                                );
                            })}
                        </ul>
                    )}
                    {menu.status === 'error' && (
                        <div className={MENU_AREA_CLASS}>
                            <LoadError error={menu.error} onRetry={menu.retry} compact />
                        </div>
                    )}
                    {(menu.status === 'loading' || menu.status === 'idle') && (
                        <LoadingArea className={MENU_AREA_CLASS}>
                            {Array.from({ length: MENU_SKELETON_COUNT }, (_, index) => (
                                <Skeleton key={index} className="h-9 w-9 rounded-lg sm:w-20" />
                            ))}
                        </LoadingArea>
                    )}
                </nav>
                <div className="justify-self-end">
                    <UserMenu />
                </div>
            </div>
        </header>
    );
};

export default HeaderMenu;
