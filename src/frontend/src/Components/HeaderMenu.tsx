import { Link } from 'react-router';
import { useMainMenu } from '@/Hooks/useMainMenu';
import { Icons, menuIcon } from './Icons';

const USER = { name: 'Miquel', surname: 'Gibert' };

const HeaderMenu = () => {
    const menuItems = useMainMenu();
    const UserIcon = Icons.user;
    const ChevronIcon = Icons.chevronDown;

    return (
        <header className="bg-neutral-200 shadow-sm">
            <nav className="hidden items-center justify-between px-10 py-6 md:flex">
                <ul className="flex items-center gap-6 font-medium text-gray-200">
                    <li className="mr-10 text-2xl font-bold text-brand-100">GTO-G</li>
                    {menuItems.map((item) => {
                        const ItemIcon = item.icon ? menuIcon(item.icon) : null;
                        return (
                            <li key={item.id} className="flex items-center gap-2 hover:text-brand-100">
                                {ItemIcon && <ItemIcon aria-hidden className="size-[1em]" />}
                                <Link to={item.route} className="transition">
                                    {item.name}
                                </Link>
                            </li>
                        );
                    })}
                </ul>
                <ul className="flex items-center gap-5 font-medium text-gray-200">
                    <li className="flex items-center gap-2 hover:text-brand-100">
                        <UserIcon aria-hidden className="size-[1em] fill-current" />
                        <Link to="/user" className="hidden transition lg:flex">
                            {USER.name} {USER.surname[0]}
                        </Link>
                        <Link to="/user" className="flex transition lg:hidden">
                            {USER.name[0]}
                            {USER.surname[0]}
                        </Link>
                        <ChevronIcon aria-hidden className="size-[1em]" />
                    </li>
                </ul>
            </nav>
            <nav className="flex items-center justify-between px-10 py-6 md:hidden">
                <ul className="flex items-center gap-8 font-medium text-gray-200">
                    <li className="text-2xl font-bold text-brand-100">GTO-G</li>
                    {menuItems.map((item) => {
                        const ItemIcon = menuIcon(item.icon ?? '');
                        return (
                            <li key={item.id} className="flex items-center gap-2">
                                <Link
                                    to={item.route}
                                    aria-label={item.name}
                                    className="text-2xl transition hover:text-brand-100"
                                >
                                    <ItemIcon aria-hidden className="size-[1em]" />
                                </Link>
                            </li>
                        );
                    })}
                </ul>
                <ul className="flex items-center gap-5 font-medium text-gray-200">
                    <li>
                        <Link to="/user" aria-label="User" className="text-2xl transition hover:text-brand-100">
                            <UserIcon aria-hidden className="size-[1em] fill-current" />
                        </Link>
                    </li>
                </ul>
            </nav>
        </header>
    );
};

export default HeaderMenu;
