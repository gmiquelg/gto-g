import clsx from 'clsx';
import { Link, NavLink } from 'react-router';
import { useMainMenu } from '@/Hooks/useMainMenu';
import { useTranslation, type Translate } from '@/Hooks/usePreferences';
import { isTranslationKey } from '@/I18n/I18n';
import { menuIcon } from './Icons';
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

/** Top bar (logo and user menu) and, below it, the main navigation from the database. */
const HeaderMenu = () => {
    const menuItems = useMainMenu();
    const { t } = useTranslation();

    return (
        <header className="sticky top-0 z-30 bg-panel shadow-header">
            <div className="flex h-16 items-center justify-between gap-4 border-b border-line-header px-[var(--page-gutter)]">
                <Logo />
                <UserMenu />
            </div>
            <nav className="overflow-x-auto border-b border-line-header">
                <ul className="mx-auto flex min-h-12 w-full max-w-[var(--content-max-width)] min-w-max items-center gap-1 px-[var(--page-gutter)] lg:justify-center">
                    {menuItems.map((item) => {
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
            </nav>
        </header>
    );
};

export default HeaderMenu;
