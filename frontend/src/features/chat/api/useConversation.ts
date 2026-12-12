import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { unwrap, uploadFile } from '@/shared/api/unwrap';

export type MessageResponse = components['schemas']['MessageResponse'];
export type ConversationResponse = components['schemas']['ConversationResponse'];
export type MaskedCallResponse = components['schemas']['MaskedCallResponse'];

const key = (shiftId: string) => ['conversation', shiftId] as const;

/** API-SV12-013 (US-11-003). */
export function useConversation(shiftId: string) {
  return useQuery({
    queryKey: [...key(shiftId), 'info'],
    queryFn: () => unwrap(apiClient.GET('/api/v1/conversations/{shiftId}', { params: { path: { shiftId } } })),
  });
}

/** API-SV12-004: latest 50 messages (newest first from the server). */
export function useMessages(shiftId: string) {
  return useQuery({
    queryKey: [...key(shiftId), 'messages'],
    queryFn: () =>
      unwrap(
        apiClient.GET('/api/v1/conversations/{shiftId}/messages', {
          params: { path: { shiftId }, query: { page: 0, size: 50 } },
        }),
      ),
  });
}

/** API-SV12-005 (+ API-SV12-011 when a photo is attached). */
export function useSendMessage(shiftId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async ({ content, photo }: { content: string; photo?: File }) => {
      const attachmentKey = photo
        ? (
            await uploadFile<components['schemas']['AttachmentResponse']>(
              `/api/v1/conversations/${shiftId}/attachments`,
              photo,
            )
          ).attachmentKey
        : undefined;
      return unwrap(
        apiClient.POST('/api/v1/conversations/{shiftId}/messages', {
          params: { path: { shiftId } },
          body: { content: content || undefined, attachmentKey },
        }),
      );
    },
    onSuccess: () => client.invalidateQueries({ queryKey: [...key(shiftId), 'messages'] }),
  });
}

/** API-SV12-006 (US-11-004): masked call during T−2h → T+2h. */
export function useMaskedCall(shiftId: string) {
  return useMutation({
    mutationFn: () => unwrap(apiClient.POST('/api/v1/masked-calls', { body: { shiftId } })),
  });
}
