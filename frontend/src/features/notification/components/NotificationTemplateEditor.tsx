import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcDataTable } from '@/shared/ui/web/HcDataTable';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';
import {
  useNotificationTemplates,
  useUpsertTemplate,
  type NotificationTemplateResponse,
} from '../api/useNotifications';

type Channel = 'IN_APP' | 'WEB_PUSH' | 'EMAIL' | 'SMS';
const SAMPLE = { bookingCode: 'HC-1024', shiftTime: '08:00 02/12', time: '08:05', amount: '350.000 ₫', name: 'Lan' };

/**
 * Template list + editor with preview and versioning (US-11-005, API-SV12-007/008). Rendered inside TV2's
 * PolicyAdminPage (WF-A-05, tab "Mẫu thông báo").
 */
export function NotificationTemplateEditor() {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const templates = useNotificationTemplates();
  const upsert = useUpsertTemplate();
  const [editing, setEditing] = useState<NotificationTemplateResponse>();
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [preview, setPreview] = useState<string>();

  const edit = (template: NotificationTemplateResponse) => {
    setEditing(template);
    setTitle(template.titleTemplate ?? '');
    setBody(template.bodyTemplate ?? '');
    setPreview(undefined);
  };
  const submit = (previewOnly: boolean) =>
    editing?.templateCode &&
    upsert.mutate(
      {
        code: editing.templateCode,
        body: {
          channel: (editing.channel ?? 'IN_APP') as Channel,
          language: editing.language ?? 'vi',
          titleTemplate: title,
          bodyTemplate: body,
          sampleVariables: SAMPLE,
          previewOnly,
        },
      },
      {
        onSuccess: (r) =>
          previewOnly
            ? setPreview(t('notificationAdmin.previewResult', { title: r.previewTitle, body: r.previewBody }))
            : setEditing(undefined),
      },
    );

  return (
    <section className="flex flex-col gap-hc-md">
      <h2 className="text-hc-title">{t('notificationAdmin.templatesTitle')}</h2>
      <HcDataTable
        caption={t('notificationAdmin.templatesTitle')}
        rows={templates.data ?? []}
        getRowKey={(r) => r.id ?? `${r.templateCode}-${r.channel}-${r.language}`}
        loading={templates.isPending}
        error={templates.isError ? { onRetry: () => void templates.refetch() } : undefined}
        onRowClick={edit}
        columns={[
          { key: 'code', header: t('notificationAdmin.code'), renderCell: (r) => r.templateCode },
          { key: 'channel', header: t('notificationAdmin.channel'), renderCell: (r) => r.channel },
          { key: 'lang', header: t('notificationAdmin.language'), renderCell: (r) => r.language },
          { key: 'title', header: t('notificationAdmin.titleTemplate'), renderCell: (r) => r.titleTemplate },
          {
            key: 'version',
            header: 'v',
            align: 'right',
            renderCell: (r) => t('notificationAdmin.versionLabel', { version: r.templateVersion }),
          },
        ]}
      />
      <HcDetailDrawer
        open={Boolean(editing)}
        onOpenChange={(open) => !open && setEditing(undefined)}
        title={`${editing?.templateCode ?? ''} · ${editing?.channel ?? ''}`}
        subtitle={editing ? t('notificationAdmin.versionLabel', { version: editing.templateVersion }) : undefined}
        footer={
          <div className="flex gap-hc-sm">
            <HcSecondaryButton loading={upsert.isPending} onClick={() => submit(true)}>
              {t('common.preview')}
            </HcSecondaryButton>
            <HcPrimaryButton loading={upsert.isPending} onClick={() => submit(false)}>
              {t('notificationAdmin.saveVersion')}
            </HcPrimaryButton>
          </div>
        }
      >
        <div className="flex flex-col gap-hc-md">
          <HcTextField
            label={t('notificationAdmin.titleTemplate')}
            value={title}
            maxLength={200}
            onChange={(e) => setTitle(e.target.value)}
          />
          <HcTextField
            label={t('notificationAdmin.bodyTemplate')}
            multiline
            rows={5}
            maxLength={4000}
            value={body}
            onChange={(e) => setBody(e.target.value)}
          />
          {preview && (
            <p role="status" className="rounded-hc-sm bg-hc-info-subtle p-hc-md text-hc-body text-hc-info">
              {preview}
            </p>
          )}
        </div>
      </HcDetailDrawer>
      <HcSnackbar
        open={upsert.isError}
        tone="danger"
        message={errorMessage(upsert.error) ?? ''}
        onClose={upsert.reset}
      />
    </section>
  );
}
