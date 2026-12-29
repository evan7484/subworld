// 웹 푸시를 받아 알림으로 띄운다. 화면을 저장해 두거나 요청을 가로채지는 않는다.
self.addEventListener("push", (event) => {
  let news = {};
  try {
    news = event.data.json();
  } catch {}
  event.waitUntil(
    self.registration.showNotification(news.title || "서브월드", {
      body: news.body || "찜한 상품에 소식이 있습니다.",
      icon: "/icon-192.png",
      tag: "news",
      data: { url: news.url || "/collection" },
    }),
  );
});

self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  const target = new URL(event.notification.data?.url || "/collection", self.location.origin);
  // 다른 사이트로는 보내지 않는다.
  const url = target.origin === self.location.origin ? target.href : self.location.origin;
  event.waitUntil(
    self.clients.matchAll({ type: "window", includeUncontrolled: true }).then(async (windows) => {
      const open = windows.find((w) => w.url === url);
      if (open) return open.focus();
      return self.clients.openWindow(url);
    }),
  );
});
