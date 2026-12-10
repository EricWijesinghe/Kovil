import { createRequire } from "node:module";
import { describe, expect, it, vi } from "vitest";
import { bridgeCsp, bridgeHtml, bridgeHeaders } from "./turnstileBridge";

// jsdom ships no types and @types/jsdom is not a dependency; this is the slice the test uses.
type Dom = { window: Window & typeof globalThis };
type DomOptions = { runScripts: "dangerously"; beforeParse: (win: Window) => void };
const { JSDOM } = createRequire(import.meta.url)("jsdom") as { JSDOM: new (html: string, opts: DomOptions) => Dom };

const API = "https://api.example.test";
type Options = Record<string, (arg?: string) => void>;

function load(opts: { api?: string; config?: unknown; status?: number; native?: boolean } = {}) {
  const posted: string[] = [];
  const rendered: Options[] = [];
  const fetchMock = vi.fn(async () => ({ ok: (opts.status ?? 200) === 200, json: async () => opts.config ?? { turnstileSiteKey: "site-key" } }));
  const dom = new JSDOM(bridgeHtml(opts.api ?? API, "en"), {
    runScripts: "dangerously",
    beforeParse(win) {
      Object.assign(win, {
        fetch: fetchMock,
        turnstile: { render: (_el: unknown, o: Options) => { rendered.push(o); return "w1"; } },
        ...(opts.native === false ? {} : { ReactNativeWebView: { postMessage: (m: string) => posted.push(m) } }),
      });
    },
  });
  const win = dom.window as unknown as { kovilTurnstileReady: () => void };
  const ready = async () => {
    win.kovilTurnstileReady();
    await new Promise((r) => setTimeout(r, 0));
  };
  return { posted: () => posted.map((m) => JSON.parse(m) as unknown), rendered, fetchMock, ready, dom };
}

describe("turnstile bridge page", () => {
  it("reads the site key from public config without cookies and posts the token once", async () => {
    const page = load();
    await page.ready();
    expect(page.fetchMock).toHaveBeenCalledWith(`${API}/v1/config/public?audience=customer`, { credentials: "omit", cache: "no-store" });
    expect(page.rendered[0]?.sitekey).toBe("site-key");
    page.rendered[0]?.callback?.("tok-1");
    page.rendered[0]?.["error-callback"]?.();
    expect(page.posted()).toEqual([{ type: "turnstile", token: "tok-1" }]);
  });

  it("posts an error when the challenge fails", async () => {
    const page = load();
    await page.ready();
    page.rendered[0]?.["error-callback"]?.();
    expect(page.posted()).toEqual([{ type: "turnstile", error: "challenge_failed" }]);
  });

  it("posts an error and renders nothing when the site key is unset", async () => {
    const page = load({ config: { turnstileSiteKey: null } });
    await page.ready();
    expect(page.rendered).toHaveLength(0);
    expect(page.posted()).toEqual([{ type: "turnstile", error: "site_key_missing" }]);
  });

  it("posts an error when public config is unavailable", async () => {
    const page = load({ status: 503 });
    await page.ready();
    expect(page.posted()).toEqual([{ type: "turnstile", error: "config_unavailable" }]);
  });

  it("does not throw outside the app WebView", async () => {
    const page = load({ native: false });
    await page.ready();
    expect(() => page.rendered[0]?.callback?.("tok")).not.toThrow();
  });

  it("loads only the Cloudflare script and escapes the embedded API origin", () => {
    const html = bridgeHtml("https://x.test/</script><script>alert(1)", "ko");
    expect(html).not.toContain("</script><script>alert(1)");
    expect(html).toContain('lang="ko"');
    const dom = load().dom;
    const srcs = [...dom.window.document.querySelectorAll("script[src]")].map((s) => s.getAttribute("src"));
    expect(srcs).toEqual(["https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit&onload=kovilTurnstileReady"]);
  });

  it("is never cached and only talks to Cloudflare and the API", () => {
    expect(bridgeHeaders(API)["Cache-Control"]).toBe("no-store");
    const csp = bridgeCsp(API);
    expect(csp).toContain("script-src 'unsafe-inline' https://challenges.cloudflare.com");
    expect(csp).toContain("frame-src https://challenges.cloudflare.com");
    expect(csp).toContain(`connect-src ${API}`);
    expect(csp).toContain("frame-ancestors 'none'");
  });
});
