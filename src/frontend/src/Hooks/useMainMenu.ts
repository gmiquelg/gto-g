import { useEffect, useState } from 'react';
import { getMenuItems, MAIN_MENU_CODE, type MenuItem } from '@/Api/MenuApi';
import { isAbort } from './IsAbort';

/** Items of the main menu, loaded once from the backend. Empty while loading or on error. */
export function useMainMenu(): MenuItem[] {
    const [items, setItems] = useState<MenuItem[]>([]);

    useEffect(() => {
        const controller = new AbortController();
        getMenuItems(MAIN_MENU_CODE, controller.signal)
            .then(setItems)
            .catch((error: unknown) => {
                if (!isAbort(error)) console.error('Failed to fetch menu', error);
            });
        return () => controller.abort();
    }, []);

    return items;
}
