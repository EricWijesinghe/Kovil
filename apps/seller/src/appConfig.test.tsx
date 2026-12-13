import { afterEach, describe, expect, it, vi } from "vitest";
import { act } from "react";
import { createRoot } from "react-dom/client";
import { renderToStaticMarkup } from "react-dom/server";
import { AppConfigProvider } from "@kovil/config/app-config";
import { DEFAULT_APP_CONFIG, parseAppConfig } from "@kovil/config/app-config-client";
import { createSellerAppConfig, customLogoUrl } from "./appConfig";
import { Logo } from "./ui/Logo";

const BASE = "https://api.example.test";
const CUSTOM_LOGO = "https://cdn.example.test/brand/logo.webp";

const memoryStore = () => {
  const map = new Map<string, string>();
  return { map, getItem: (k: string) => map.get(k) ?? null, setItem: (k: string, v: string) => void map.set(k, v) };
};

afterEach(() => {
  vi.unstubAllGlobals();
});

describe("createSellerAppConfig", () => {
  it("serves bundled defaults before load", () => {
    expect(createSellerAppConfig(BASE, memoryStore()).getSnapshot()).toEqual(DEFAULT_APP_CONFIG);
  });

  it("replaces the default app name with the remote value after load", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => new Response(JSON.stringify({ appName: "Seller Remote" }), { status: 200, headers: { ETag: '"e1"' } })),
    );
    const client = createSellerAppConfig(BASE, memoryStore());
    await client.load();
    expect(client.getSnapshot().appName).toBe("Seller Remote");
  });

  it("stores the last good copy in localStorage for the next startup", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => new Response(JSON.stringify({ appName: "Stored" }), { status: 200, headers: { ETag: '"e2"' } })),
    );
    const store = memoryStore();
    await createSellerAppConfig(BASE, store).load();
    expect(store.map.get("kovil.appConfig.v1")).toContain("Stored");
  });
});

describe("customLogoUrl", () => {
  it("keeps the bundled logo (null) when the remote logo is not custom", () => {
    expect(customLogoUrl(parseAppConfig({ logo: { url: CUSTOM_LOGO, custom: false } }))).toBeNull();
  });

  it("returns the remote URL only when custom", () => {
    expect(customLogoUrl(parseAppConfig({ logo: { url: CUSTOM_LOGO, custom: true } }))).toBe(CUSTOM_LOGO);
  });
});

describe("Logo under AppConfigProvider", () => {
  const renderLogo = (client: ReturnType<typeof createSellerAppConfig>) =>
    renderToStaticMarkup(
      <AppConfigProvider client={client}>
        <Logo />
      </AppConfigProvider>,
    );

  it("renders the bundled wordmark before load", () => {
    const html = renderLogo(createSellerAppConfig(BASE, memoryStore()));
    expect(html).toContain(">kovil<");
    expect(html).not.toContain("<img");
  });

  it("swaps in the remote logo once a custom logo loads", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () =>
        new Response(JSON.stringify({ logo: { url: CUSTOM_LOGO, custom: true } }), { status: 200, headers: { ETag: '"e3"' } }),
      ),
    );
    (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
    const client = createSellerAppConfig(BASE, memoryStore());
    const host = document.createElement("div");
    document.body.appendChild(host);
    const root = createRoot(host);
    await act(async () => {
      root.render(
        <AppConfigProvider client={client}>
          <Logo />
        </AppConfigProvider>,
      );
    });
    await act(async () => {
      await client.load();
    });
    expect(host.querySelector("img")?.getAttribute("src")).toBe(CUSTOM_LOGO);
    act(() => root.unmount());
    host.remove();
  });
});
