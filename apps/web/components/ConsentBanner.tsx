"use client";

import { useState, useSyncExternalStore } from "react";
import { CONSENT_KEY, serializeConsent } from "@/lib/consent";
import { t } from "@/lib/messages";
import type { Locale } from "@/lib/locales";

const subscribe = (onChange: () => void) => {
  window.addEventListener("storage", onChange);
  return () => window.removeEventListener("storage", onChange);
};
const readDecided = () => window.localStorage.getItem(CONSENT_KEY) !== null;

export function ConsentBanner({ locale }: { locale: Locale }) {
  const decidedOnDisk = useSyncExternalStore(subscribe, readDecided, () => true);
  const [dismissed, setDismissed] = useState(false);
  if (decidedOnDisk || dismissed) return null;

  const decide = (analytics: boolean) => {
    window.localStorage.setItem(CONSENT_KEY, serializeConsent(analytics, new Date()));
    setDismissed(true);
  };

  return (
    <section role="region" aria-labelledby="k-consent-title" className="k-glass k-consent">
      <h2 id="k-consent-title">{t(locale, "w.consent.title")}</h2>
      <p>{t(locale, "w.consent.body")}</p>
      <div className="k-consent-actions">
        <button type="button" onClick={() => decide(false)}>
          {t(locale, "w.consent.reject")}
        </button>
        <button type="button" onClick={() => decide(true)} className="k-primary">
          {t(locale, "w.consent.accept")}
        </button>
      </div>
    </section>
  );
}
