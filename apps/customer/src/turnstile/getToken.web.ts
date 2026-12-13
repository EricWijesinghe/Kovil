import { color } from "@kovil/ui";
import { awaitToken, TOKEN_TIMEOUT_MS, type Settle } from "./token";

/** Web (Expo web on *.kovilstyle.com): the Cloudflare widget renders in-page, explicit mode. */
interface TurnstileApi {
  render(el: HTMLElement, options: Record<string, unknown>): string | undefined;
  remove(widgetId: string): void;
}

const SCRIPT_URL = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";
const turnstileGlobal = () => (window as { turnstile?: TurnstileApi }).turnstile;

let loading: Promise<TurnstileApi> | null = null;
function loadTurnstile(): Promise<TurnstileApi> {
  const ready = turnstileGlobal();
  if (ready) return Promise.resolve(ready);
  loading ??= new Promise<TurnstileApi>((resolve, reject) => {
    const script = document.createElement("script");
    script.src = SCRIPT_URL;
    script.async = true;
    const fail = () => {
      loading = null;
      script.remove();
      reject(new Error("turnstile script unavailable"));
    };
    script.onload = () => {
      const api = turnstileGlobal();
      if (api) resolve(api);
      else fail();
    };
    script.onerror = fail;
    document.head.appendChild(script);
  });
  return loading;
}

function overlay(onDismiss: () => void): { root: HTMLDivElement; box: HTMLDivElement } {
  const root = document.createElement("div");
  Object.assign(root.style, { position: "fixed", inset: "0", display: "flex", alignItems: "center", justifyContent: "center", background: color.scrim, zIndex: "10000" });
  const box = document.createElement("div");
  root.appendChild(box);
  root.addEventListener("click", (e) => { if (e.target === root) onDismiss(); });
  document.body.appendChild(root);
  return { root, box };
}

function render(api: TurnstileApi, box: HTMLElement, siteKey: string, settle: Settle): string | undefined {
  return api.render(box, {
    sitekey: siteKey,
    callback: (token: string) => settle({ token }),
    "error-callback": () => settle({ error: "challenge_failed" }),
    "expired-callback": () => settle({ error: "expired" }),
    "timeout-callback": () => settle({ error: "timeout" }),
  });
}

export function getTurnstileToken(siteKey: string): Promise<string> {
  return awaitToken((settle) => {
    const { root, box } = overlay(() => settle({ error: "cancelled" }));
    let widgetId: string | undefined;
    loadTurnstile().then(
      (api) => { if (root.isConnected) widgetId = render(api, box, siteKey, settle); },
      () => settle({ error: "script_unavailable" }),
    );
    return () => {
      if (widgetId) turnstileGlobal()?.remove(widgetId);
      root.remove();
    };
  }, TOKEN_TIMEOUT_MS);
}
