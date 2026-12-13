import { SERVICE_WORKER } from "./serviceWorker";

describe("console service worker policy", () => {
  it("installs new builds immediately and takes control of open tabs", () => {
    expect(SERVICE_WORKER.registerType).toBe("autoUpdate");
    expect(SERVICE_WORKER.workbox.skipWaiting).toBe(true);
    expect(SERVICE_WORKER.workbox.clientsClaim).toBe(true);
  });

  it("drops caches from old builds", () => {
    expect(SERVICE_WORKER.workbox.cleanupOutdatedCaches).toBe(true);
  });

  it("precaches the entry bundle so the build does not fail on its size", () => {
    expect(SERVICE_WORKER.workbox.maximumFileSizeToCacheInBytes).toBeGreaterThan(2 * 1024 * 1024);
  });
});
