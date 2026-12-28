/* HomeCare Service Worker – US-15-014 (PWA shell + safe shift schedule cache, TV2) & US-11-001 (Web Push, TV1).
 * R-17 / US-15-014 Business Rule: NEVER cache detailed health records, photos, identity documents, or auth tokens.
 * Logout sends { type: 'HC_CLEAR_PWA_CACHE' } to wipe all caches immediately.
 */
const SHELL_CACHE = 'hc-shell-v1';
const SCHEDULE_CACHE = 'hc-schedule-v1';
const SHELL_ASSETS = ['/', '/manifest.webmanifest', '/favicon.svg'];
const NEVER_CACHE_PATTERNS = [
  '/health-profile',
  '/health-log',
  '/vital-signs',
  '/medications',
  '/photos',
  '/prescriptions',
  '/consents',
  '/accounts',
  '/otp',
  '/me/session',
  '/logout',
  '/oauth2',
  '/login',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches
      .open(SHELL_CACHE)
      .then((cache) => cache.addAll(SHELL_ASSETS).catch(() => undefined))
      .then(() => self.skipWaiting()),
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(keys.filter((k) => k !== SHELL_CACHE && k !== SCHEDULE_CACHE).map((k) => caches.delete(k))),
      )
      .then(() => self.clients.claim()),
  );
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  if (NEVER_CACHE_PATTERNS.some((p) => url.pathname.includes(p))) return;

  // Cache today/tomorrow caregiver schedule (network-first, offline fallback) per US-15-014
  if (url.pathname === '/api/v1/shifts/me') {
    event.respondWith(
      fetch(req)
        .then((res) => {
          if (res.ok) {
            event.waitUntil(
              res
                .clone()
                .json()
                .then(async (shifts) => {
                  if (!Array.isArray(shifts)) return;
                  const today = new Date();
                  today.setHours(0, 0, 0, 0);
                  const afterTomorrow = new Date(today);
                  afterTomorrow.setDate(today.getDate() + 2);
                  const safeShifts = shifts.filter((shift) => {
                    const start = new Date(shift.startAt);
                    return start >= today && start < afterTomorrow;
                  });
                  const cache = await caches.open(SCHEDULE_CACHE);
                  await cache.put(
                    req,
                    new Response(JSON.stringify(safeShifts), {
                      headers: { 'Content-Type': 'application/json' },
                    }),
                  );
                  await cache.put('/hc-schedule-snapshot-at', new Response(new Date().toISOString()));
                })
                .catch(() => undefined),
            );
          }
          return res;
        })
        .catch(() => caches.match(req).then((hit) => hit || Response.error())),
    );
    return;
  }

  // Static app shell assets (JS/CSS/fonts/navigation fallback)
  if (req.mode === 'navigate' || url.pathname.startsWith('/assets/') || SHELL_ASSETS.includes(url.pathname)) {
    event.respondWith(
      fetch(req)
        .then((res) => {
          if (res.ok && !url.pathname.startsWith('/api/')) {
            const copy = res.clone();
            caches.open(SHELL_CACHE).then((c) => c.put(req, copy));
          }
          return res;
        })
        .catch(() =>
          caches.match(req).then((hit) => hit || caches.match('/').then((root) => root || Response.error())),
        ),
    );
  }
});

self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'HC_CLEAR_PWA_CACHE') {
    event.waitUntil(caches.keys().then((keys) => Promise.all(keys.map((k) => caches.delete(k)))));
  }
});

self.addEventListener('push', (event) => {
  let data = { title: 'HomeCare', body: '', url: '/' };
  try {
    data = Object.assign(data, event.data ? event.data.json() : {});
  } catch {
    data.body = event.data ? event.data.text() : '';
  }
  const urgent = data.type === 'SOS' || data.type === 'VITAL_ALERT' || data.type === 'NO_SHOW';
  event.waitUntil(
    self.registration.showNotification(data.title, {
      body: data.body,
      icon: '/favicon.svg',
      badge: '/favicon.svg',
      tag: data.id,
      requireInteraction: urgent,
      data: { url: data.url || '/' },
    }),
  );
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const target = new URL(
    event.notification.data && event.notification.data.url ? event.notification.data.url : '/',
    self.location.origin,
  );
  if (target.origin !== self.location.origin) return;
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((clients) => {
      for (const client of clients) {
        if ('focus' in client) {
          client.navigate(target.href);
          return client.focus();
        }
      }
      return self.clients.openWindow(target.href);
    }),
  );
});
