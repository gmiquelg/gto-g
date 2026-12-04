import {
    BookOpen,
    Check,
    ChevronDown,
    Circle,
    Club,
    Diamond,
    Dumbbell,
    Eye,
    EyeOff,
    Heart,
    House,
    Info,
    LogOut,
    Monitor,
    Moon,
    Play,
    RotateCw,
    Settings,
    Spade,
    Square,
    Sun,
    User,
    X,
    type LucideIcon,
} from 'lucide-react';
import type { Suit } from '@/Poker/Cards';

/**
 * Every icon of the app goes through this module, so the icon set can be replaced in one place (for example with
 * lucide-react-native in a mobile app).
 */
export type Icon = LucideIcon;

export const Icons = {
    check: Check,
    chevronDown: ChevronDown,
    circle: Circle,
    close: X,
    eye: Eye,
    eyeOff: EyeOff,
    info: Info,
    logOut: LogOut,
    monitor: Monitor,
    moon: Moon,
    play: Play,
    refresh: RotateCw,
    settings: Settings,
    stop: Square,
    sun: Sun,
    user: User,
} as const satisfies Record<string, Icon>;

export const SUIT_ICONS: Readonly<Record<Suit, Icon>> = { s: Spade, h: Heart, d: Diamond, c: Club };

/** Icon keys stored in `menu_item.icon`. */
const MENU_ICONS = new Map<string, Icon>([
    ['home', House],
    ['trainer', Dumbbell],
    ['study', BookOpen],
    ['user', User],
]);

/** Icon for a menu key; unknown keys get a neutral circle so bad data never breaks the header. */
export function menuIcon(key: string): Icon {
    return MENU_ICONS.get(key) ?? Circle;
}
