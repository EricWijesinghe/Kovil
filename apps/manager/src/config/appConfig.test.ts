import { afterEach, describe, expect, it, vi } from "vitest";
import { DEFAULT_APP_CONFIG, parseAppConfig } from "@kovil/config/app-config-client";
import { createAppConfig, customLogoUrl, memoryStore } from "./appConfig";

const BASE = "https://api.example.test";
const CUSTOM_LOGO = "https://cdn.example.test/brand/logo.webp";

afterEach(() => {
  vi.unstubAllGlobals();
});

describe("memoryStore", () => {
  it("returns null for a missing key and the last value written", () => {
    const store = memoryStore();
    expect(store.getItem("kovil.appConfig.v1")).toBeNull();
    store.setItem("kovil.appConfig.v1", "{}");
    expect(store.getItem("kovil.appConfig.v1")).toBe("{}");
  });
});

describe("createAppConfig", () => {
  it("serves bundled defaults before any load", () => {
    const client = createAppConfig(BASE);
    expect(client.getSnapshot()).toEqual(DEFAULT_APP_CONFIG);
  });

  it("replaces the default app name with the remote value after load", async () => {
    const body = { version: 4, appName: "KOVIL Remote" };
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => new Response(JSON.stringify(body), { status: 200, headers: { ETag: '"e1"' } })),
    );
    const client = createAppConfig(BASE);
    await client.load();
    expect(client.getSnapshot().appName).toBe("KOVIL Remote");
  });

  it("keeps bundled defaults when the network fails and nothing is stored", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => {
        throw new TypeError("network down");
      }),
    );
    const client = createAppConfig(BASE);
    await expect(client.load()).resolves.toEqual(DEFAULT_APP_CONFIG);
  });
});

describe("customLogoUrl", () => {
  it("keeps the bundled logo (null) when the remote logo is not marked custom", () => {
    expect(customLogoUrl(parseAppConfig({ logo: { url: CUSTOM_LOGO, custom: false } }))).toBeNull();
  });

  it("keeps the bundled logo (null) when no logo URL is set", () => {
    expect(customLogoUrl(parseAppConfig({ logo: { url: null, custom: true } }))).toBeNull();
    expect(customLogoUrl(DEFAULT_APP_CONFIG)).toBeNull();
  });

  it("returns the remote URL only when custom and https", () => {
    expect(customLogoUrl(parseAppConfig({ logo: { url: CUSTOM_LOGO, custom: true } }))).toBe(CUSTOM_LOGO);
  });

  it("rejects a non-https logo URL even when marked custom", () => {
    expect(customLogoUrl(parseAppConfig({ logo: { url: "http://cdn.example.test/x.png", custom: true } }))).toBeNull();
  });
});
