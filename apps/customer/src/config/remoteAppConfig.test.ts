import { afterEach, describe, expect, it, vi } from "vitest";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { AppConfigProvider, useAppConfig } from "@kovil/config/app-config";
import { DEFAULT_APP_CONFIG, parseAppConfig } from "@kovil/config/app-config-client";
import type { AppConfig } from "@kovil/config/app-config-client";
import {
  businessLines,
  createAppConfig,
  customLogoUrl,
  legalDocUrl,
  supportContactFor,
} from "./appConfig";

const BASE = "https://api.example.test";
const CUSTOM_LOGO = "https://cdn.example.test/brand/logo.webp";

const remote = (overrides: Record<string, unknown> = {}): AppConfig =>
  parseAppConfig({
    version: 4,
    appName: "KOVIL Remote",
    logo: { url: CUSTOM_LOGO, custom: true },
    legal: {
      termsUrl: "https://kovil.example/terms",
      privacyUrl: "https://kovil.example/privacy",
      companyName: "코빌 주식회사",
      ceoName: "홍길동",
      businessRegNo: "000-00-00000",
      mailOrderNo: "2026-서울-0000",
      address: "서울특별시 어딘가",
    },
    support: { email: "help@kovil.example", phone: "02-000-0000", hours: "10-18" },
    ...overrides,
  });

const memoryStore = () => {
  const map = new Map<string, string>();
  return { map, getItem: (k: string) => map.get(k) ?? null, setItem: (k: string, v: string) => void map.set(k, v) };
};

afterEach(() => {
  vi.unstubAllGlobals();
});

describe("createAppConfig", () => {
  it("serves bundled defaults before any load", () => {
    const client = createAppConfig(BASE, null);
    expect(client.getSnapshot()).toEqual(DEFAULT_APP_CONFIG);
  });

  it("replaces the default app name with the remote value after load", async () => {
    const body = { version: 4, appName: "KOVIL Remote" };
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => new Response(JSON.stringify(body), { status: 200, headers: { ETag: '"e1"' } })),
    );
    const client = createAppConfig(BASE, memoryStore());
    await client.load();
    expect(client.getSnapshot().appName).toBe("KOVIL Remote");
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
    expect(customLogoUrl(remote())).toBe(CUSTOM_LOGO);
  });
});

describe("legalDocUrl", () => {
  const WEB = "https://kovil.example";

  it("prefers the remote terms and privacy URLs", () => {
    expect(legalDocUrl("terms", remote(), WEB)).toBe("https://kovil.example/terms");
    expect(legalDocUrl("privacy", remote(), WEB)).toBe("https://kovil.example/privacy");
  });

  it("falls back to the web legal page when no remote URL is set", () => {
    expect(legalDocUrl("terms", DEFAULT_APP_CONFIG, WEB)).toBe(`${WEB}/legal/terms`);
    expect(legalDocUrl("refund", remote(), WEB)).toBe(`${WEB}/legal/refund`);
  });

  it("returns null when neither a remote URL nor a web origin exists", () => {
    expect(legalDocUrl("privacy", DEFAULT_APP_CONFIG, "")).toBeNull();
  });
});

describe("businessLines", () => {
  it("lists only the business and contact values that are set", () => {
    expect(businessLines(remote())).toEqual([
      "코빌 주식회사",
      "홍길동",
      "000-00-00000",
      "2026-서울-0000",
      "서울특별시 어딘가",
      "help@kovil.example",
      "02-000-0000",
      "10-18",
    ]);
  });

  it("is empty for bundled defaults", () => {
    expect(businessLines(DEFAULT_APP_CONFIG)).toEqual([]);
  });
});

describe("supportContactFor", () => {
  it("prefers the remote support contact over the build-time env value", () => {
    expect(supportContactFor(remote(), { email: "env@x.example", phone: "010-0000-0000" })).toEqual({
      email: "help@kovil.example",
      phone: "02-000-0000",
    });
  });

  it("falls back to the build-time env value when the remote value is null", () => {
    expect(supportContactFor(DEFAULT_APP_CONFIG, { email: "env@x.example", phone: undefined })).toEqual({
      email: "env@x.example",
    });
  });
});

describe("AppConfigProvider wiring", () => {
  it("renders children with bundled defaults before load", () => {
    const client = createAppConfig(BASE, null);
    const Probe = () => createElement("span", null, useAppConfig().appName);
    const html = renderToStaticMarkup(
      createElement(AppConfigProvider, { client }, createElement(Probe)),
    );
    expect(html).toBe("<span>KOVIL</span>");
  });
});
