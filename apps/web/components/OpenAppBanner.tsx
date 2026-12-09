"use client";

import { useState, useSyncExternalStore } from "react";
import { OPEN_APP_KEY, appProductLink, shouldShowOpenApp } from "@/lib/pwa";

export type OpenAppLabels = { title: string; body: string; open: string; close: string };

/** Mobile-web banner that opens the same product in the app. Closing it hides it for 7 days. */
export function OpenAppBanner({ productId, labels }: { productId: string; labels: OpenAppLabels }) {
  const [closed, setClosed] = useState(false);
  const visible = useSyncExternalStore(
    () => () => {},
    () => shouldShowOpenApp(window.localStorage.getItem(OPEN_APP_KEY), Date.now()),
    () => false,
  );

  if (!visible || closed) return null;

  const close = () => {
    window.localStorage.setItem(OPEN_APP_KEY, String(Date.now()));
    setClosed(true);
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
