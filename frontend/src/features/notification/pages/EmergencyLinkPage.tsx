// US-11-006 – trang mở từ SMS cho liên hệ khẩn cấp không có app (không có WF riêng; dùng khung WF-S-01). NM-0346.
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { useParams } from 'react-router';
import { apiClient } from '@/shared/api/apiClient';
import { unwrap } from '@/shared/api/unwrap';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcIcon } from '@/shared/ui/display/HcIcon';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

/** One-time link (24 h): shows only what happened and the hotline – no address, no health data. */
export function EmergencyLinkPage() {
  const { t } = useTranslation();
  const { token = '' } = useParams();
  const errorMessage = useApiErrorMessage();
  const link = useQuery({
    queryKey: ['emergency-link', token],
    queryFn: () => unwrap(apiClient.GET('/api/v1/emergency-links/{token}', { params: { path: { token } } })),
    retry: false,
    staleTime: Infinity,
  });

  return (
    <main id="main" className="mx-auto flex min-h-screen max-w-hc-content flex-col gap-hc-lg p-hc-md md:p-hc-xl">
      <h1 className="flex items-center gap-hc-sm text-hc-display">
        <HcIcon name="emergency" className="text-hc-danger" />
        {t('emergency.title')}
      </h1>
      {link.isPending && <HcLoading lines={3} />}
      {link.isError && <HcErrorState title={errorMessage(link.error)} />}
      {link.data && (
        <section className="flex flex-col gap-hc-md rounded-hc-md border border-hc-danger bg-hc-surface p-hc-lg">
          <p className="text-hc-subtitle">{link.data.message}</p>
          <a
            href={`tel:${link.data.hotline ?? ''}`}
            className="flex min-h-hc-touch items-center justify-center gap-hc-sm rounded-hc-sm bg-hc-danger px-hc-md text-hc-subtitle text-hc-on-primary"
          >
            <HcIcon name="call" dense />
            {t('emergency.call', { hotline: link.data.hotline })}
          </a>
          <p className="text-hc-caption text-hc-text-secondary">
            {t('emergency.validUntil', {
              time: link.data.expiresAt ? AppFormatters.dateTime(link.data.expiresAt) : '',
            })}
          </p>
        </section>
      )}
      <HcEmergencyBanner />
    </main>
  );
}
