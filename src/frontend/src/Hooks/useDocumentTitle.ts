import { useEffect } from 'react';
import { useTranslation } from './usePreferences';

/** Sets the browser tab title to `page | GTO-G`, in the current language. */
export function useDocumentTitle(page: string): void {
    const { t } = useTranslation();
    useEffect(() => {
        document.title = t('app.documentTitle', { page });
    }, [t, page]);
}
