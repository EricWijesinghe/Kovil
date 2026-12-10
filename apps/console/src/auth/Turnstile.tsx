import { useQuery } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { emailCodeApi } from "../api/instance";
import { LOCALE, t } from "../i18n/useT";

export const TURNSTILE_SCRIPT_URL = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";

interface TurnstileApi {
  render: (el: HTMLElement, opts: Record<string, unknown>) => string;
  remove: (id: string) => void;
}

const turnstileGlobal = (): TurnstileApi | undefined => (window as { turnstile?: TurnstileApi }).turnstile;

let loading: Promise<TurnstileApi> | null = null;

/** Injects the Cloudflare script once; a failed load can be retried by the next widget. */
export function loadTurnstile(): Promise<TurnstileApi> {
  const ready = turnstileGlobal();
  if (ready) return Promise.resolve(ready);
  loading ??= new Promise<TurnstileApi>((resolve, reject) => {
    const script = document.createElement("script");
    script.src = TURNSTILE_SCRIPT_URL;
    script.async = true;
    script.onload = () => {
      const api = turnstileGlobal();
      if (api) resolve(api);
      else reject(new Error("TURNSTILE_UNAVAILABLE"));
    };
    script.onerror = () => {
      loading = null;
      script.remove();
      reject(new Error("TURNSTILE_UNAVAILABLE"));
    };
    document.head.appendChild(script);
  });
  return loading;
}

/**
 * Bot check for sign-in requests. Reports a token, or null when expired or failed. Without a site key in
 * public config it shows a blocking error and never reports a token, so the caller cannot submit.
 * Tokens are single-use: remount (change `key`) after each submit.
 */
export function TurnstileField({ onToken }: { onToken: (token: string | null) => void }) {
  const siteKey = useQuery({ queryKey: ["turnstile-site-key"], queryFn: () => emailCodeApi.turnstileSiteKey(), retry: false, staleTime: Infinity });
  if (siteKey.isPending) return null;
  if (!siteKey.data) return <p role="alert" className="text-sm text-danger">{t("devSignIn.turnstileMissing")}</p>;
  return <TurnstileWidget siteKey={siteKey.data} onToken={onToken} />;
}

function TurnstileWidget({ siteKey, onToken }: { siteKey: string; onToken: (token: string | null) => void }) {
  const host = useRef<HTMLDivElement>(null);
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    let live = true;
    let widgetId: string | undefined;
    loadTurnstile()
      .then((ts) => {
        if (!live || !host.current) return;
        widgetId = ts.render(host.current, {
          sitekey: siteKey,
          language: LOCALE,
          callback: (token: string) => onToken(token),
          "expired-callback": () => onToken(null),
          "error-callback": () => onToken(null),
        });
      })
      .catch(() => live && setFailed(true));
    return () => {
      live = false;
      if (widgetId) turnstileGlobal()?.remove(widgetId);
    };
  }, [siteKey, onToken]);
  if (failed) return <p role="alert" className="text-sm text-danger">{t("devSignIn.turnstileFailed")}</p>;
  return <div ref={host} data-testid="turnstile" />;
}
