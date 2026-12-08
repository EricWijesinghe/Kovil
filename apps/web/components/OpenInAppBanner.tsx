"use client";

import { useState, useSyncExternalStore } from "react";
import { APP_URL } from "@/lib/site";
import { t } from "@/lib/messages";
import type { Locale } from "@/lib/locales";
import { OPEN_APP_DISMISS_KEY, isOpenAppSnoozed, parseDismissStamp } from "@/lib/openInApp";

const subscribe = (onChange: () => void) => {
  window.addEventListener("storage", onChange);
  return () => window.removeEventListener("storage", onChange);
};
const readSnoozed = () =>
  isOpenAppSnoozed(parseDismissStamp(window.localStorage.getItem(OPEN_APP_DISMISS_KEY)), Date.now());

/** Mobile-web bar on shared product links. Hidden on the server and for 7 days after dismissal. */
export function OpenInAppBanner({ locale, productId }: { locale: Locale; productId: string }) {
  const snoozed = useSyncExternalStore(subscribe, readSnoozed, () => true);
  const [dismissed, setDismissed] = useState(false);
  if (snoozed || dismissed) return null;

  const dismiss = () => {
    window.localStorage.setItem(OPEN_APP_DISMISS_KEY, String(Date.now()));
    setDismissed(true);
  };

  return (
    <section role="region" aria-label={t(locale, "w.openApp.title")} className="k-glass k-open-app">
      <p>{t(locale, "w.openApp.title")}</p>
      <div className="k-consent-actions">
        <button type="button" onClick={dismiss}>
          {t(locale, "w.openApp.close")}
        </button>
        <a href={`${APP_URL}/product/${encodeURIComponent(productId)}`} className="k-primary">
          {t(locale, "w.openApp.open")}
        </a>
      </div>
    </section>
  );
}
