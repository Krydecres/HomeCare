/* HomeCare service worker – Web Push part (US-11-001, TV1).
 * TODO(stub): TV2 hoàn thiện khi làm PWA (US-15-014): gộp phần cache/offline vào file này, giữ nguyên 2 handler dưới.
 * Payload (notification-service DeliveryServiceImpl): {"id","type","title","body","url"} – never health data.
 */
self.addEventListener('push', (event) => {
  let data = { title: 'HomeCare', body: '', url: '/' };
  try {
    data = Object.assign(data, event.data ? event.data.json() : {});
  } catch (e) {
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
