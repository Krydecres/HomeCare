// WF-S-06 Trung tâm thông báo (US-11-001, US-11-006). NM-0127.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useNavigate } from 'react-router';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcTextButton } from '@/shared/ui/buttons/HcTextButton';
import { HcIcon } from '@/shared/ui/display/HcIcon';
import { HcListTile } from '@/shared/ui/display/HcListTile';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcPermissionState } from '@/shared/ui/feedback/HcPermissionState';
import { HcChip } from '@/shared/ui/inputs/HcChip';
import { HcSwitch } from '@/shared/ui/inputs/HcSwitch';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcTabs } from '@/shared/ui/navigation/HcTabs';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import {
  useMarkRead,
  useNotifications,
  usePreferences,
  useUpdatePreference,
  type NotificationResponse,
} from '../api/useNotifications';
import { useRealtimeNotifications } from '../api/useRealtime';
import { useEnablePush, usePushState } from '../api/useWebPush';

const ICONS: Record<string, string> = {
  SOS: 'emergency',
  VITAL_ALERT: 'monitor_heart',
  NO_SHOW: 'person_off',
  SHIFT_OFFER: 'work',
  NEW_MESSAGE: 'chat',
  PAYMENT_SUCCEEDED: 'payments',
  PAYMENT_REFUNDED: 'currency_exchange',
  BROADCAST: 'campaign',
};

function NotificationList() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [page, setPage] = useState(0);
  const list = useNotifications(unreadOnly, page);
  const markRead = useMarkRead();
  const live = useRealtimeNotifications(true);

  const open = (n: NotificationResponse) => {
    if (!n.read && n.id) markRead.mutate(n.id);
    if (n.deepLink) void navigate(n.deepLink);
  };

  return (
    <div className="flex flex-col gap-hc-md">
      <div className="flex flex-wrap items-center gap-hc-sm">
        <HcChip label={t('common.all')} selected={!unreadOnly} onClick={() => setUnreadOnly(false)} />
        <HcChip label={t('notification.unreadOnly')} selected={unreadOnly} onClick={() => setUnreadOnly(true)} />
        {live && <HcStatusBadge label={t('notification.realtime')} tone="success" icon="bolt" />}
        <span className="flex-1" />
        <HcTextButton onClick={() => markRead.mutate('all')}>{t('notification.markAllRead')}</HcTextButton>
      </div>
      {list.isPending && <HcLoading lines={5} />}
      {list.isError && <HcErrorState onRetry={() => void list.refetch()} />}
      {list.data && list.data.content?.length === 0 && (
        <HcEmptyState icon="notifications_off" title={t('notification.empty')} />
      )}
      <ul className="flex flex-col gap-hc-xs">
        {(list.data?.content ?? []).map((n) => (
          <li
            key={n.id}
            className={`rounded-hc-sm border ${n.read ? 'border-hc-border bg-hc-surface' : 'border-hc-primary bg-hc-primary-subtle'}`}
          >
            <HcListTile
              leading={
                <HcIcon
                  name={ICONS[n.type ?? ''] ?? 'notifications'}
                  className={n.type === 'SOS' ? 'text-hc-danger' : 'text-hc-primary'}
                />
              }
              title={n.title ?? ''}
              subtitle={`${n.body ?? ''} · ${n.createdAt ? AppFormatters.dateTime(n.createdAt) : ''}`}
              trailing={n.read ? undefined : <span className="sr-only">{t('notification.unreadOnly')}</span>}
              onClick={() => open(n)}
              chevron={Boolean(n.deepLink)}
            />
          </li>
        ))}
      </ul>
      {(list.data?.page?.totalPages ?? 0) > 1 && (
        <div className="flex justify-between">
          <HcTextButton disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
            {t('ui.prevPage')}
          </HcTextButton>
          <HcTextButton disabled={page + 1 >= (list.data?.page?.totalPages ?? 0)} onClick={() => setPage((p) => p + 1)}>
            {t('ui.nextPage')}
          </HcTextButton>
        </div>
      )}
    </div>
  );
}

function NotificationSettings() {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const preferences = usePreferences();
  const update = useUpdatePreference();
  const push = usePushState();
  const enable = useEnablePush();
  const isIos = typeof navigator !== 'undefined' && /iPad|iPhone|iPod/.test(navigator.userAgent);

  return (
    <div className="flex flex-col gap-hc-lg">
      <section className="flex flex-col gap-hc-sm rounded-hc-md border border-hc-border bg-hc-surface p-hc-lg">
        {push.data === 'subscribed' ? (
          <p className="flex items-center gap-hc-sm text-hc-body text-hc-success">
            <HcIcon name="notifications_active" dense />
            {t('notification.pushOn')}
          </p>
        ) : push.data === 'denied' ? (
          <HcPermissionState permission="notifications" status="denied" />
        ) : (
          <>
            <p className="text-hc-body">{t('notification.pushOff')}</p>
            {isIos && <p className="text-hc-caption text-hc-text-secondary">{t('notification.iosHint')}</p>}
            <HcPrimaryButton
              icon="notifications_active"
              loading={enable.isPending}
              disabled={push.data === 'unsupported'}
              onClick={() => enable.mutate()}
            >
              {t('notification.enablePush')}
            </HcPrimaryButton>
          </>
        )}
      </section>
      {preferences.isPending && <HcLoading lines={6} />}
      {preferences.isError && <HcErrorState onRetry={() => void preferences.refetch()} />}
      <ul className="flex flex-col gap-hc-sm rounded-hc-md border border-hc-border bg-hc-surface p-hc-lg">
        {(preferences.data?.items ?? []).map((item) => (
          <li key={item.type}>
            <HcSwitch
              label={t(`notification.types.${item.type ?? ''}`)}
              description={item.locked ? t('notification.locked') : undefined}
              checked={Boolean(item.enabled)}
              disabled={Boolean(item.locked)}
              onCheckedChange={(enabled) => item.type && update.mutate({ type: item.type, enabled })}
            />
          </li>
        ))}
      </ul>
      <HcSnackbar
        open={update.isError || enable.isError}
        tone="danger"
        message={errorMessage(update.error ?? enable.error) ?? ''}
        onClose={() => {
          update.reset();
          enable.reset();
        }}
      />
    </div>
  );
}

export function NotificationCenterPage({ initialTab = 'list' }: { initialTab?: 'list' | 'settings' }) {
  const { t } = useTranslation();
  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader title={t('notification.title')} />
      <HcTabs
        defaultValue={initialTab}
        items={[
          { value: 'list', label: t('notification.title'), icon: 'notifications', content: <NotificationList /> },
          { value: 'settings', label: t('notification.settings'), icon: 'tune', content: <NotificationSettings /> },
        ]}
      />
    </div>
  );
}
