import clsx from 'clsx';
import { useEffect, useId, useRef, useState, type KeyboardEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { useAuth } from '@/Hooks/useAuth';
import { useTranslation } from '@/Hooks/usePreferences';
import { Icons } from './Icons';

// Highlight on hover, and on focus only when it comes from the keyboard: opening the menu with the mouse focuses
// the first item, which must not look hovered.
const ITEM_CLASS =
    'flex min-h-11 w-full items-center gap-3 rounded-[0.45rem] px-3 text-left text-base text-fg transition-colors hover:bg-raised hover:text-brand-fg focus:outline-hidden focus-visible:bg-raised focus-visible:text-brand-fg';

/**
 * The logged-in user's button in the header, opening Profile, Settings and Log out. Keyboard: arrows, Home and End
 * move between items; Escape closes and returns to the button.
 */
const UserMenu = () => {
    const { user, logOut } = useAuth();
    const { t } = useTranslation();
    const navigate = useNavigate();
    const [open, setOpen] = useState(false);
    const rootRef = useRef<HTMLDivElement>(null);
    const buttonRef = useRef<HTMLButtonElement>(null);
    const itemsRef = useRef<(HTMLElement | null)[]>([]);
    const menuId = useId();
    const UserIcon = Icons.user;
    const ChevronIcon = Icons.chevronDown;

    useEffect(() => {
        if (!open) return;
        itemsRef.current[0]?.focus();
        const closeOutside = (event: PointerEvent) => {
            if (!rootRef.current?.contains(event.target as Node)) setOpen(false);
        };
        document.addEventListener('pointerdown', closeOutside);
        return () => document.removeEventListener('pointerdown', closeOutside);
    }, [open]);

    const close = () => {
        setOpen(false);
        buttonRef.current?.focus();
    };

    const onMenuKeyDown = (event: KeyboardEvent) => {
        const items = itemsRef.current.filter((item): item is HTMLElement => item !== null);
        const index = items.indexOf(document.activeElement as HTMLElement);
        const focusAt = (next: number) => items[(next + items.length) % items.length]?.focus();
        switch (event.key) {
            case 'ArrowDown':
                focusAt(index + 1);
                break;
            case 'ArrowUp':
                focusAt(index - 1);
                break;
            case 'Home':
                focusAt(0);
                break;
            case 'End':
                focusAt(items.length - 1);
                break;
            case 'Escape':
                close();
                break;
            case 'Tab':
                setOpen(false);
                return;
            default:
                return;
        }
        event.preventDefault();
    };

    const handleLogOut = async () => {
        setOpen(false);
        await logOut();
        navigate('/login', { replace: true });
    };

    const ProfileIcon = Icons.user;
    const SettingsIcon = Icons.settings;
    const LogOutIcon = Icons.logOut;

    // Nothing for the instant between logging out and leaving the page.
    if (!user) return null;
    const fullName = `${user.name} ${user.surname}`;

    return (
        <div ref={rootRef} className="relative">
            <button
                ref={buttonRef}
                type="button"
                aria-haspopup="menu"
                aria-expanded={open}
                aria-controls={open ? menuId : undefined}
                aria-label={t('userMenu.label', { name: fullName })}
                onClick={() => setOpen((current) => !current)}
                onKeyDown={(event) => {
                    if (event.key === 'ArrowDown' && !open) {
                        event.preventDefault();
                        setOpen(true);
                    }
                }}
                className="inline-flex min-h-11 items-center gap-2 rounded-[0.55rem] px-2.5 text-base font-medium text-fg transition-colors hover:bg-raised aria-expanded:bg-raised"
            >
                <UserIcon aria-hidden className="size-[1em] fill-current" />
                <span className="hidden sm:inline">
                    {user.name} {user.surname[0]}
                </span>
                <span className="sm:hidden">
                    {user.name[0]}
                    {user.surname[0]}
                </span>
                <ChevronIcon
                    aria-hidden
                    className={clsx(
                        'size-[1.1em] transition-transform motion-reduce:transition-none',
                        open && 'rotate-180',
                    )}
                />
            </button>

            {open && (
                <div
                    id={menuId}
                    role="menu"
                    aria-label={fullName}
                    onKeyDown={onMenuKeyDown}
                    className="absolute top-[calc(100%+0.45rem)] right-0 z-50 grid w-[min(15rem,calc(100vw-2rem))] rounded-xl border border-line bg-overlay p-1.5 shadow-popover"
                >
                    <div className="min-w-0 px-3 pt-1.5 pb-2" title={user.email}>
                        <p className="truncate font-medium text-fg-strong">{fullName}</p>
                        <p className="truncate text-xs text-fg-muted">{user.email}</p>
                    </div>
                    <Link
                        ref={(element) => {
                            itemsRef.current[0] = element;
                        }}
                        role="menuitem"
                        tabIndex={-1}
                        to="/profile"
                        onClick={() => setOpen(false)}
                        className={ITEM_CLASS}
                    >
                        <ProfileIcon aria-hidden className="size-[1em]" />
                        {t('userMenu.profile')}
                    </Link>
                    <Link
                        ref={(element) => {
                            itemsRef.current[1] = element;
                        }}
                        role="menuitem"
                        tabIndex={-1}
                        to="/settings"
                        onClick={() => setOpen(false)}
                        className={ITEM_CLASS}
                    >
                        <SettingsIcon aria-hidden className="size-[1em]" />
                        {t('userMenu.settings')}
                    </Link>
                    <button
                        ref={(element) => {
                            itemsRef.current[2] = element;
                        }}
                        type="button"
                        role="menuitem"
                        tabIndex={-1}
                        onClick={() => void handleLogOut()}
                        className={ITEM_CLASS}
                    >
                        <LogOutIcon aria-hidden className="size-[1em]" />
                        {t('userMenu.logOut')}
                    </button>
                </div>
            )}
        </div>
    );
};

export default UserMenu;
