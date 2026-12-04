import { getMenuItems, MAIN_MENU_CODE, type MenuItem } from '@/Api/MenuApi';
import { useRequest, type Request } from './useRequest';

/** Items of the main menu, loaded once from the backend. */
export function useMainMenu(): Request<MenuItem[]> {
    return useRequest(MAIN_MENU_CODE, getMenuItems);
}
