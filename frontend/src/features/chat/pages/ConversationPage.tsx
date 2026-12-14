// WF-S-07 Chat & gọi (US-11-003, US-11-004). NM-0128.
import { useQueryClient } from '@tanstack/react-query';
import { useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useParams } from 'react-router';
import { useRealtime } from '@/features/notification/api/useRealtime';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcTextButton } from '@/shared/ui/buttons/HcTextButton';
import { HcChatBubble } from '@/shared/ui/display/HcChatBubble';
import { HcIcon } from '@/shared/ui/display/HcIcon';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { useConversation, useMaskedCall, useMessages, useSendMessage } from '../api/useConversation';

export function ConversationPage() {
  const { t } = useTranslation();
  const { shiftId = '' } = useParams();
  const errorMessage = useApiErrorMessage();
  const client = useQueryClient();
  const conversation = useConversation(shiftId);
  const messages = useMessages(shiftId);
  const send = useSendMessage(shiftId);
  const call = useMaskedCall(shiftId);
  const [text, setText] = useState('');
  const [photo, setPhoto] = useState<File>();
  const fileInput = useRef<HTMLInputElement>(null);

  useRealtime(conversation.data ? `/topic/conversations/${shiftId}` : null, () => {
    void client.invalidateQueries({ queryKey: ['conversation', shiftId, 'messages'] });
  });

  if (conversation.isPending) return <HcLoading lines={6} />;
  if (conversation.isError) {
    return <HcErrorState title={errorMessage(conversation.error)} onRetry={() => void conversation.refetch()} />;
  }

  const info = conversation.data;
  const isStaff = info.myRole === 'STAFF';
  const canWrite = info.open && !isStaff;
  const ordered = [...(messages.data?.content ?? [])].reverse();

  const submit = () => {
    if (!text.trim() && !photo) return;
    send.mutate(
      { content: text.trim(), photo },
      {
        onSuccess: () => {
          setText('');
          setPhoto(undefined);
        },
      },
    );
  };

  return (
    <div className="flex flex-col gap-hc-md">
      <HcPageHeader
        title={t('chat.title')}
        actions={
          !isStaff && (
            <HcSecondaryButton
              icon="call"
              disabled={!info.canCall}
              loading={call.isPending}
              title={info.canCall ? undefined : t('chat.callUnavailable')}
              onClick={() => call.mutate()}
            >
              {t('chat.call')}
            </HcSecondaryButton>
          )
        }
      />
      <p role="note" className="flex gap-hc-sm rounded-hc-sm bg-hc-warning-subtle p-hc-md text-hc-body text-hc-warning">
        <HcIcon name="shield" dense />
        {isStaff ? t('chat.staffView') : t('chat.warning')}
      </p>
      {call.data && (
        <p role="status" className="rounded-hc-sm bg-hc-info-subtle p-hc-md text-hc-body text-hc-info">
          {t('chat.callInfo', {
            number: call.data.dialNumber,
            extension: call.data.extension,
            time: call.data.expiresAt ? AppFormatters.time(call.data.expiresAt) : '',
          })}
        </p>
      )}

      <section
        aria-live="polite"
        aria-label={t('chat.title')}
        className="flex min-h-hc-touch flex-col gap-hc-sm rounded-hc-md border border-hc-border bg-hc-surface p-hc-md"
      >
        {messages.isPending && <HcLoading lines={4} />}
        {messages.isError && <HcErrorState onRetry={() => void messages.refetch()} />}
        {messages.data && ordered.length === 0 && <HcEmptyState icon="forum" title={t('chat.empty')} />}
        {ordered.map((m) => (
          <div key={m.id} className="flex flex-col gap-hc-xs">
            <HcChatBubble
              side={m.mine ? 'mine' : 'theirs'}
              message={m.content ?? t('chat.photo')}
              timestamp={m.createdAt ? AppFormatters.time(m.createdAt) : ''}
              senderName={m.mine ? t('chat.me') : t('chat.other')}
              masked={Boolean(m.masked)}
            />
            {m.attachmentUrl && (
              <a
                href={m.attachmentUrl}
                target="_blank"
                rel="noopener noreferrer"
                className={`text-hc-caption font-semibold text-hc-primary ${m.mine ? 'self-end' : 'self-start'}`}
              >
                <HcIcon name="image" dense /> {t('chat.photo')}
              </a>
            )}
          </div>
        ))}
      </section>

      {info.open ? (
        canWrite && (
          <form
            className="flex flex-col gap-hc-sm md:flex-row md:items-end"
            onSubmit={(e) => {
              e.preventDefault();
              submit();
            }}
          >
            <div className="flex-1">
              <HcTextField
                label={t('chat.placeholder')}
                value={text}
                maxLength={2000}
                onChange={(e) => setText(e.target.value)}
              />
            </div>
            <input
              ref={fileInput}
              type="file"
              accept="image/jpeg,image/png,image/webp"
              className="sr-only"
              aria-label={t('chat.attach')}
              onChange={(e) => setPhoto(e.target.files?.[0])}
            />
            <HcTextButton icon="add_photo_alternate" type="button" onClick={() => fileInput.current?.click()}>
              {photo ? photo.name : t('chat.attach')}
            </HcTextButton>
            <HcPrimaryButton type="submit" icon="send" loading={send.isPending}>
              {t('chat.send')}
            </HcPrimaryButton>
          </form>
        )
      ) : (
        <p className="text-hc-body text-hc-text-secondary">{t('chat.closed')}</p>
      )}

      <HcSnackbar
        open={send.isError || call.isError}
        tone="danger"
        message={errorMessage(send.error ?? call.error) ?? ''}
        onClose={() => {
          send.reset();
          call.reset();
        }}
      />
    </div>
  );
}
