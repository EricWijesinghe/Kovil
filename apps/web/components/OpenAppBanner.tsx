"use client";

import { useEffect, useState } from "react";
import { OPEN_APP_KEY, appProductLink, shouldShowOpenApp } from "@/lib/pwa";

export type OpenAppLabels = { title: string; body: string; open: string; close: string };

/** Mobile-web banner that opens the same product in the app. Closing it hides it for 7 days. */
export function OpenAppBanner({ productId, labels }: { productId: string; labels: OpenAppLabels }) {
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    setVisible(shouldShowOpenApp(window.localStorage.getItem(OPEN_APP_KEY), Date.now()));
  }, []);

  if (!visible) return null;

  const close = () => {
    window.localStorage.setItem(OPEN_APP_KEY, String(Date.now()));
    setVisible(false);
  };

  return (
    <aside className="k-pwa-banner" aria-label={labels.title}>
      <p>
        <strong>{labels.title}</strong>
        <span>{labels.body}</span>
      </p>
      <a href={appProductLink(productId)}>{labels.open}</a>
      <button type="button" onClick={close} aria-label={labels.close}>
        ×
      </button>
    </aside>
  );
}
