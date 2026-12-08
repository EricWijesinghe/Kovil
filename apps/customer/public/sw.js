/* global self, caches, fetch, URL */
// Web shell worker: caches the app shell and hashed static assets. API calls are never cached so prices and stock stay live.
const CACHE = "kovil-shell-v1";
const SHELL = "/";

self.addEventListener("install", (event) => {
  event.waitUntil(caches.open(CACHE).then((c) => c.add(SHELL)).catch(() => undefined).then(() => self.skipWaiting()));
});
self.addEventListener("activate", (event) => event.waitUntil(self.clients.claim()));

self.addEventListener("fetch", (event) => {
  const req = event.request;
  const url = new URL(req.url);
  if (req.method !== "GET" || url.origin !== self.location.origin) return;

  if (req.mode === "navigate") {
    event.respondWith(
      fetch(req)
        .then(async (res) => {
          if (res.ok && url.pathname === SHELL) (await caches.open(CACHE)).put(SHELL, res.clone());
          return res;
        })
        // shortcut: offline navigation serves the cached home shell for any route, upgrade to per-route precache when routes are enumerated.
        .catch(() => caches.match(SHELL)),
    );
    return;
  }

  if (!url.pathname.startsWith("/_expo/") && !url.pathname.startsWith("/assets/")) return;
  event.respondWith(
    caches.open(CACHE).then(async (cache) => {
      const hit = await cache.match(req);
      if (hit) return hit;
      const res = await fetch(req);
      if (res.ok) await cache.put(req, res.clone());
      return res;
    }),
  );
});
