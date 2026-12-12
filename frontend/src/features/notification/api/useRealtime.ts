import { Client, type IMessage, type StompSubscription } from '@stomp/stompjs';
import { useQueryClient } from '@tanstack/react-query';
import { useEffect, useRef, useState } from 'react';
import { apiClient } from '@/shared/api/apiClient';
import { unwrap } from '@/shared/api/unwrap';
import { NOTIFICATIONS_KEY } from './useNotifications';

/**
 * Realtime over WebSocket /ws (STOMP, API-SV12-010, OQ-042). Each (re)connect first asks the BFF for a one-time
 * ticket (GET /api/v1/me/ws-ticket, 60 s) and sends it in the CONNECT frame – the browser never holds a token (R-08).
 */
export function createRealtimeClient(onConnected: (client: Client) => void): Client {
  const scheme = window.location.protocol === 'https:' ? 'wss' : 'ws';
  const client = new Client({
    brokerURL: `${scheme}://${window.location.host}/ws`,
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    beforeConnect: async () => {
      try {
        const ticket = await unwrap(apiClient.GET('/api/v1/me/ws-ticket'));
        client.connectHeaders = { ticket: ticket.ticket ?? '' };
      } catch {
        // No session / realtime not configured: stop quietly, the page still works with normal fetching.
        void client.deactivate();
      }
    },
    onConnect: () => onConnected(client),
  });
  return client;
}

/** Subscribes to {@code destination} while the component is mounted; returns whether the socket is connected. */
export function useRealtime(destination: string | null, onMessage: (body: unknown) => void): boolean {
  const [connected, setConnected] = useState(false);
  const handler = useRef(onMessage);
  useEffect(() => {
    handler.current = onMessage;
  }, [onMessage]);

  useEffect(() => {
    // Unit tests (jsdom) have no /ws server; Playwright and the real app do.
    if (!destination || typeof WebSocket === 'undefined' || import.meta.env.MODE === 'test') return undefined;
    let subscription: StompSubscription | undefined;
    const client = createRealtimeClient((c) => {
      setConnected(true);
      subscription = c.subscribe(destination, (message: IMessage) => {
        try {
          handler.current(JSON.parse(message.body) as unknown);
        } catch {
          handler.current(message.body);
        }
      });
    });
    client.onWebSocketClose = () => setConnected(false);
    client.activate();
    return () => {
      subscription?.unsubscribe();
      void client.deactivate();
    };
  }, [destination]);

  return connected;
}

/** Notification center live: a pushed notification refreshes the list and the bell badge (US-11-001). */
export function useRealtimeNotifications(enabled: boolean): boolean {
  const client = useQueryClient();
  return useRealtime(enabled ? '/user/queue/notifications' : null, () => {
    void client.invalidateQueries({ queryKey: NOTIFICATIONS_KEY });
  });
}
