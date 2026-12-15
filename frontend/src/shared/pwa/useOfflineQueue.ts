import { useCallback, useEffect, useState } from 'react';
import { CSRF_COOKIE, CSRF_HEADER, readCookie } from '@/shared/api/apiClient';

/**
 * Offline IndexedDB FIFO queue ONLY for shift check-in / check-out / checklist actions (US-15-014, NM-0201, R-17).
 * Never stores tokens, photos, or detailed health records. Wiped completely on logout.
 */
export type OfflineActionKind = 'CHECK_IN' | 'CHECK_OUT' | 'TASK_TOGGLE';

export interface OfflineQueuedAction {
  idempotencyKey: string;
  kind: OfflineActionKind;
  endpoint: string;
  method: 'POST' | 'PUT';
  payload: Record<string, string | number | boolean | null>;
  deviceTimestamp: string;
}

const DB_NAME = 'homecare-offline-db';
const STORE_NAME = 'shift-action-queue';
const DB_VERSION = 1;

function openQueueDb(): Promise<IDBDatabase | null> {
  if (typeof indexedDB === 'undefined') return Promise.resolve(null);
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME, { keyPath: 'idempotencyKey' });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

export async function readQueuedActions(): Promise<OfflineQueuedAction[]> {
  const db = await openQueueDb();
  if (!db) return [];
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readonly');
    const req = tx.objectStore(STORE_NAME).getAll();
    req.onsuccess = () => {
      db.close();
      const items = (req.result as OfflineQueuedAction[]).sort((a, b) =>
        a.deviceTimestamp.localeCompare(b.deviceTimestamp),
      );
      resolve(items);
    };
    req.onerror = () => {
      db.close();
      reject(req.error);
    };
  });
}

export async function putQueuedAction(action: OfflineQueuedAction): Promise<void> {
  const db = await openQueueDb();
  if (!db) return;
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite');
    tx.objectStore(STORE_NAME).put(action);
    tx.oncomplete = () => {
      db.close();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error);
    };
  });
}

export async function deleteQueuedAction(idempotencyKey: string): Promise<void> {
  const db = await openQueueDb();
  if (!db) return;
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite');
    tx.objectStore(STORE_NAME).delete(idempotencyKey);
    tx.oncomplete = () => {
      db.close();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error);
    };
  });
}

/** Wipes IndexedDB offline queue and Service Worker caches on logout (US-15-014, R-17). */
export async function clearPwaStorageOnLogout(): Promise<void> {
  try {
    const db = await openQueueDb();
    if (db) {
      await new Promise<void>((resolve) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        tx.objectStore(STORE_NAME).clear();
        tx.oncomplete = () => {
          db.close();
          resolve();
        };
        tx.onerror = () => {
          db.close();
          resolve();
        };
      });
    }
  } catch {
    // Ignore storage cleanup errors in restricted contexts
  }

  if (typeof caches !== 'undefined') {
    await caches
      .keys()
      .then((keys) => Promise.all(keys.map((k) => caches.delete(k))))
      .catch(() => undefined);
  }
  if (typeof navigator !== 'undefined' && navigator.serviceWorker?.controller) {
    navigator.serviceWorker.controller.postMessage({ type: 'HC_CLEAR_PWA_CACHE' });
  }
}

export function registerPwaServiceWorker(): void {
  if (typeof window === 'undefined' || !window.isSecureContext) return;
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('/sw.js').catch(() => undefined);
  }
}

export function useOfflineQueue() {
  const [online, setOnline] = useState<boolean>(() => (typeof navigator === 'undefined' ? true : navigator.onLine));
  const [pending, setPending] = useState<OfflineQueuedAction[]>([]);
  const [syncing, setSyncing] = useState(false);

  const refresh = useCallback(async () => {
    const items = await readQueuedActions().catch(() => []);
    setPending(items);
  }, []);

  const flush = useCallback(async () => {
    if (typeof navigator !== 'undefined' && !navigator.onLine) return;
    setSyncing(true);
    try {
      const items = await readQueuedActions();
      for (const item of items) {
        const csrf = readCookie(CSRF_COOKIE);
        const headers: Record<string, string> = {
          'Content-Type': 'application/json',
          'Idempotency-Key': item.idempotencyKey,
        };
        if (csrf) headers[CSRF_HEADER] = decodeURIComponent(csrf);

        const res = await fetch(new URL(item.endpoint, window.location.origin), {
          method: item.method,
          credentials: 'same-origin',
          headers,
          body: JSON.stringify({
            ...item.payload,
            idempotencyKey: item.idempotencyKey,
            deviceTimestamp: item.deviceTimestamp,
          }),
        });
        if (res.ok || (res.status >= 400 && res.status < 500 && res.status !== 408 && res.status !== 429)) {
          await deleteQueuedAction(item.idempotencyKey);
        } else {
          break;
        }
      }
      await refresh();
    } finally {
      setSyncing(false);
    }
  }, [refresh]);

  const enqueue = useCallback(
    async (
      input: Omit<OfflineQueuedAction, 'idempotencyKey' | 'deviceTimestamp'> & {
        idempotencyKey?: string;
        deviceTimestamp?: string;
      },
    ) => {
      const action: OfflineQueuedAction = {
        idempotencyKey: input.idempotencyKey ?? crypto.randomUUID(),
        deviceTimestamp: input.deviceTimestamp ?? new Date().toISOString(),
        kind: input.kind,
        endpoint: input.endpoint,
        method: input.method,
        payload: input.payload,
      };
      await putQueuedAction(action);
      await refresh();
      if (typeof navigator === 'undefined' || navigator.onLine) {
        await flush();
      }
      return action;
    },
    [flush, refresh],
  );

  useEffect(() => {
    let cancelled = false;
    void readQueuedActions()
      .then((items) => {
        if (!cancelled) {
          setPending(items);
        }
      })
      .catch(() => undefined);
    const handleOnline = () => {
      setOnline(true);
      void flush();
    };
    const handleOffline = () => setOnline(false);
    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    return () => {
      cancelled = true;
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
    };
  }, [flush]);

  return { online, pendingCount: pending.length, pending, syncing, enqueue, flush };
}
