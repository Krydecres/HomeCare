import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcDataTable } from '@/shared/ui/web/HcDataTable';
import { useBroadcasts, useCreateBroadcast, type CreateBroadcastRequest } from '../api/useNotifications';

const AUDIENCE = ['CUSTOMER', 'CAREGIVER', 'CAREGIVER_PENDING', 'DISPATCHER', 'PARTNER_ORG'] as const;
type AudienceRole = (typeof AUDIENCE)[number];

/**
 * Broadcast form (US-13-007, API-SV12-009/015): audience by role + wards, preview of the recipient count, schedule.
 * Used in WF-A-08 (recruitment suggestion) and by TV2's PolicyAdminPage (WF-A-05 tab "Thông báo").
 */
export function BroadcastComposer({
  initialWard,
  initialRoles,
}: {
  initialWard?: string;
  initialRoles?: AudienceRole[];
}) {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const create = useCreateBroadcast();
  const history = useBroadcasts();
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [roles, setRoles] = useState<AudienceRole[]>(initialRoles ?? ['CAREGIVER']);
  const [wards, setWards] = useState(initialWard ?? '');
  const [scheduledAt, setScheduledAt] = useState('');
  const [preview, setPreview] = useState<number>();
  const [notice, setNotice] = useState<string>();

  const request = (previewOnly: boolean): CreateBroadcastRequest => ({
    title: title.trim(),
    body: body.trim(),
    roles,
    wardCodes: wards
      .split(',')
      .map((w) => w.trim())
      .filter(Boolean),
    scheduledAt: scheduledAt ? new Date(scheduledAt).toISOString() : undefined,
    previewOnly,
  });
  const valid = title.trim().length > 0 && body.trim().length > 0 && roles.length > 0;

  return (
    <section className="flex flex-col gap-hc-md rounded-hc-md border border-hc-border bg-hc-surface p-hc-lg">
      <h2 className="text-hc-title">{t('notificationAdmin.broadcastTitle')}</h2>
      <p className="text-hc-caption text-hc-text-secondary">{t('notificationAdmin.antiSpam')}</p>
      <HcTextField
        label={t('notificationAdmin.titleTemplate')}
        required
        maxLength={150}
        value={title}
        onChange={(e) => setTitle(e.target.value)}
      />
      <HcTextField
        label={t('notificationAdmin.bodyTemplate')}
        required
        multiline
        rows={3}
        maxLength={1000}
        value={body}
        onChange={(e) => setBody(e.target.value)}
      />
      <fieldset className="flex flex-wrap gap-hc-md">
        <legend className="text-hc-subtitle">{t('notificationAdmin.audienceRoles')}</legend>
        {AUDIENCE.map((role) => (
          <HcCheckbox
            key={role}
            label={t(`roles.${role}`)}
            checked={roles.includes(role)}
            onCheckedChange={(on) => setRoles(on ? [...roles, role] : roles.filter((r) => r !== role))}
          />
        ))}
      </fieldset>
      <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
        <HcTextField label={t('notificationAdmin.wards')} value={wards} onChange={(e) => setWards(e.target.value)} />
        <HcDateTimePicker
          label={t('notificationAdmin.scheduleAt')}
          mode="datetime-local"
          value={scheduledAt}
          onChange={(e) => setScheduledAt(e.target.value)}
        />
      </div>
      <div className="flex flex-wrap items-center gap-hc-sm">
        <HcSecondaryButton
          icon="group"
          disabled={!valid}
          loading={create.isPending && create.variables?.previewOnly === true}
          onClick={() => create.mutate(request(true), { onSuccess: (r) => setPreview(r.recipientCount ?? 0) })}
        >
          {t('notificationAdmin.previewCount')}
        </HcSecondaryButton>
        {preview !== undefined && (
          <HcStatusBadge label={t('notificationAdmin.recipients', { count: preview })} tone="info" />
        )}
        <span className="flex-1" />
        <HcPrimaryButton
          icon="campaign"
          disabled={!valid}
          loading={create.isPending && create.variables?.previewOnly === false}
          onClick={() =>
            create.mutate(request(false), {
              onSuccess: (r) => {
                setNotice(
                  r.status === 'SENT'
                    ? t('notificationAdmin.sent', { count: r.sentCount ?? 0 })
                    : t('notificationAdmin.scheduled'),
                );
                setTitle('');
                setBody('');
                setPreview(undefined);
              },
            })
          }
        >
          {t('notificationAdmin.sendBroadcast')}
        </HcPrimaryButton>
      </div>
      <HcDataTable
        caption={t('notificationAdmin.history')}
        rows={history.data?.content ?? []}
        getRowKey={(r) => r.id ?? ''}
        loading={history.isPending}
        columns={[
          { key: 'title', header: t('notificationAdmin.titleTemplate'), renderCell: (r) => r.title },
          { key: 'status', header: t('common.status'), renderCell: (r) => r.status },
          {
            key: 'when',
            header: t('notificationAdmin.scheduleAt'),
            renderCell: (r) => (r.scheduledAt ? AppFormatters.dateTime(r.scheduledAt) : ''),
          },
          {
            key: 'count',
            header: t('notificationAdmin.audienceRoles'),
            align: 'right',
            renderCell: (r) => `${r.sentCount}/${r.recipientCount}`,
          },
        ]}
      />
      <HcSnackbar
        open={Boolean(notice) || create.isError}
        tone={notice ? 'success' : 'danger'}
        message={notice ?? errorMessage(create.error) ?? ''}
        onClose={() => {
          setNotice(undefined);
          create.reset();
        }}
      />
    </section>
  );
}
