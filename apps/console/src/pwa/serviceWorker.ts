import type { VitePWAOptions } from "vite-plugin-pwa";

// Service worker policy for the console PWA. Shared by vite.config.ts and its test.
// skipWaiting + clientsClaim let a new build take over open tabs (autoUpdate reloads on control change),
// so a stale shell is never pinned. shortcut: no offline data caching; API responses are never cached.
// shortcut: entry bundle is ~2.1 MB (over workbox's 2 MiB default, which fails the console build); split the bundle, then drop this override.
const MAX_PRECACHE_FILE_BYTES = 3 * 1024 * 1024;

export const SERVICE_WORKER = {
  registerType: "autoUpdate",
  workbox: {
    navigateFallback: "index.html",
    globPatterns: ["**/*.{js,css,html,svg}"],
    skipWaiting: true,
    clientsClaim: true,
    cleanupOutdatedCaches: true,
    maximumFileSizeToCacheInBytes: MAX_PRECACHE_FILE_BYTES,
  },
} satisfies Partial<VitePWAOptions>;
