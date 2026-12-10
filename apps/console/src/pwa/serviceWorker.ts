import type { VitePWAOptions } from "vite-plugin-pwa";

// Service worker policy for the console PWA. Shared by vite.config.ts and its test.
// skipWaiting + clientsClaim let a new build take over open tabs (autoUpdate reloads on control change),
// so a stale shell is never pinned. shortcut: no offline data caching; API responses are never cached.
export const SERVICE_WORKER = {
  registerType: "autoUpdate",
  workbox: {
    navigateFallback: "index.html",
    globPatterns: ["**/*.{js,css,html,svg}"],
    skipWaiting: true,
    clientsClaim: true,
    cleanupOutdatedCaches: true,
    // The main chunk passed workbox's 2 MiB default; above it the shell is silently not precached and the build fails.
    maximumFileSizeToCacheInBytes: 3 * 1024 * 1024,
  },
} satisfies Partial<VitePWAOptions>;
