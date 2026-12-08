"use client";

import { useEffect, useState } from "react";

type InstallPromptEvent = Event & { prompt: () => Promise<unknown> };

/** Shows the native install button only when the browser offers an install prompt (Chromium/Android). */
export function InstallButton({ label }: { label: string }) {
  const [deferred, setDeferred] = useState<InstallPromptEvent | null>(null);

  useEffect(() => {
    const onPrompt = (event: Event) => {
      event.preventDefault();
      setDeferred(event as InstallPromptEvent);
    };
    window.addEventListener("beforeinstallprompt", onPrompt);
    return () => window.removeEventListener("beforeinstallprompt", onPrompt);
  }, []);

  if (!deferred) return null;

  const install = () => {
    setDeferred(null);
    void deferred.prompt();
  };

  return (
    <button type="button" className="k-pwa-install-btn" onClick={install}>
      {label}
    </button>
  );
}
