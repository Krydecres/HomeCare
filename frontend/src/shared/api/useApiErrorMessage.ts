import { useTranslation } from 'react-i18next';
import { ApiError } from './apiClient';

/** Maps an error to the Vietnamese message of its errorCode (src/i18n/vi.json "errors"), else a generic text. */
export function useApiErrorMessage() {
  const { t, i18n } = useTranslation();
  return (error: unknown): string | undefined => {
    if (!error) return undefined;
    if (error instanceof ApiError && error.errorCode && i18n.exists(`errors.${error.errorCode}`)) {
      return t(`errors.${error.errorCode}`);
    }
    if (error instanceof ApiError && error.status === 429) return t('errors.RATE_LIMITED');
    return t('common.errorGeneric');
  };
}
