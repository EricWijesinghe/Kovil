import { describe, expect, it, vi } from "vitest";
import { createAppConfigClient, DEFAULT_APP_CONFIG, isFeatureOn, parseAppConfig } from "@kovil/config/app-config-client";

const BASE = "https://api.example.test/";

const body = {
  version: 3,
  appName: "코빌",
  logo: { url: "https://cdn.example.test/brand/l.webp", custom: true },
  colors: { primary: "#111111", action: "javascript:alert(1)" },
  social: { instagram: "https://instagram.com/kovil", youtube: "http://insecure.example", evil: "https://x" },
  stores: { ios: "https://apps.apple.com/app/id1", android: null },
  support: { email: "help@kovil.example", phone: "02-000-0000", hours: "10-18", kakaoUrl: "javascript:x" },
  legal: { termsUrl: "https://kovil.example/terms", privacyUrl: "data:text/html,x" },
  features: { "client.ootd": true, "client.bad": "yes" },
  turnstileSiteKey: "0x4SITE",
  versions: { min: { ios: "1.0.0" }, latest: {}, forceUpdateMode: "soft" },
};

const memoryStore = () => {
  const map = new Map<string, string>();
  return { map, getItem: (k: string) => map.get(k) ?? null, setItem: (k: string, v: string) => void map.set(k, v) };
};

const ok = (b: unknown, etag = '"e1"') => new Response(JSON.stringify(b), { status: 200, headers: { ETag: etag } });

describe("parseAppConfig", () => {
  it("keeps safe values and drops unsafe ones", () => {
    const c = parseAppConfig(body);
    expect(c.appName).toBe("코빌");
    expect(c.logo).toEqual({ url: "https://cdn.example.test/brand/l.webp", custom: true });
    expect(c.colors).toEqual({ primary: "#111111", action: null });
    expect(c.social).toEqual({ instagram: "https://instagram.com/kovil" });
    expect(c.support.kakaoUrl).toBeNull();
    expect(c.legal.privacyUrl).toBeNull();
    expect(c.legal.termsUrl).toBe("https://kovil.example/terms");
    expect(c.features).toEqual({ "client.ootd": true });
    expect(isFeatureOn(c, "client.ootd")).toBe(true);
    expect(isFeatureOn(c, "client.bad")).toBe(false);
  });

  it("falls back to the bundled defaults for garbage", () => {
    expect(parseAppConfig(null)).toEqual(DEFAULT_APP_CONFIG);
    expect(parseAppConfig({ appName: "   ", logo: { url: "https://x.test/l.png", custom: "y" } }).logo.custom).toBe(false);
  });
});

describe("createAppConfigClient", () => {
  it("serves the stored copy first, then the fresh one, and stores it with its ETag", async () => {
    const store = memoryStore();
    store.setItem("kovil.appConfig.v1", JSON.stringify({ etag: '"old"', body: { appName: "Stored" } }));
    const fetchMock = vi.fn().mockResolvedValue(ok(body, '"e2"'));
    const client = createAppConfigClient({ baseUrl: BASE, fetch: fetchMock, storage: store });
    const seen: string[] = [];
    client.subscribe(() => seen.push(client.getSnapshot().appName));

    const final = await client.load();

    expect(seen).toEqual(["Stored", "코빌"]);
    expect(final.appName).toBe("코빌");
    expect(fetchMock).toHaveBeenCalledWith("https://api.example.test/v1/public/app-config", expect.objectContaining({ headers: expect.objectContaining({ "If-None-Match": '"old"' }) }));
    expect(JSON.parse(store.map.get("kovil.appConfig.v1") ?? "{}").etag).toBe('"e2"');
  });

  it("keeps the stored copy on 304 and on network failure", async () => {
    const store = memoryStore();
    store.setItem("kovil.appConfig.v1", JSON.stringify({ etag: '"e1"', body: { appName: "Stored" } }));
    const notModified = createAppConfigClient({ baseUrl: BASE, fetch: vi.fn().mockResolvedValue(new Response(null, { status: 304 })), storage: store });
    expect((await notModified.load()).appName).toBe("Stored");

    const offline = createAppConfigClient({ baseUrl: BASE, fetch: vi.fn().mockRejectedValue(new TypeError("offline")), storage: store });
    expect((await offline.load()).appName).toBe("Stored");
  });

  it("uses bundled defaults with no storage and no network", async () => {
    const client = createAppConfigClient({ baseUrl: BASE, fetch: vi.fn().mockResolvedValue(new Response("x", { status: 500 })) });
    expect(await client.load()).toEqual(DEFAULT_APP_CONFIG);
  });
});
