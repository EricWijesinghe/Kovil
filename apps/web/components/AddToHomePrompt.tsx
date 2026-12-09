"use client";

import { useEffect, useState, useSyncExternalStore } from "react";
import { ADD_HOME_DISMISS_KEY, VISITS_KEY, isIosSafari, parseVisits, shouldPromptAddToHome } from "@/lib/pwa";
import { InstallButton } from "@/components/InstallButton";

export type AddToHomeLabels = { title: string; body: string; close: string; install: string; more: string; moreHref: string; steps: string[] };

const SESSION_COUNTED_KEY = "kovil.visits.session";
const noopSubscribe = () => () => {};

/** Pure read: this session counts as a visit even before the effect below records it. */
function readVisible(): boolean {
  const counted = window.sessionStorage.getItem(SESSION_COUNTED_KEY) !== null;
  const visits = parseVisits(window.localStorage.getItem(VISITS_KEY)) + (counted ? 0 : 1);
  const dismissed = window.localStorage.getItem(ADD_HOME_DISMISS_KEY) !== null;
  const standalone =
    window.matchMedia?.("(display-mode: standalone)").matches === true ||
    (navigator as { standalone?: boolean }).standalone === true;
  return shouldPromptAddToHome(visits, dismissed, standalone);
}

/** Counts one visit per browser session and offers home-screen guidance from the second visit on (C-01). */
export function AddToHomePrompt({ labels }: { labels: AddToHomeLabels }) {
  const eligible = useSyncExternalStore(noopSubscribe, readVisible, () => false);
  const ios = useSyncExternalStore(noopSubscribe, () => isIosSafari(navigator.userAgent), () => false);
  const [closed, setClosed] = useState(false);

  useEffect(() => {
    if (window.sessionStorage.getItem(SESSION_COUNTED_KEY) !== null) return;
    window.sessionStorage.setItem(SESSION_COUNTED_KEY, "1");
    window.localStorage.setItem(VISITS_KEY, String(parseVisits(window.localStorage.getItem(VISITS_KEY)) + 1));
  }, []);

  if (!eligible || closed) return null;

  const close = () => {
    window.localStorage.setItem(ADD_HOME_DISMISS_KEY, String(Date.now()));
    setClosed(true);
  };

  return (
    <aside className="k-glass k-add-home" aria-label={labels.title}>
      <p>
        <strong>{labels.title}</strong>
        <span>{labels.body}</span>
      </p>
      {ios ? (
        <ol>
          {labels.steps.map((step) => (
            <li key={step}>{step}</li>
          ))}
        </ol>
      ) : (
        <InstallButton label={labels.install} />
      )}
      <a href={labels.moreHref}>{labels.more}</a>
      <button type="button" onClick={close}>
        {labels.close}
      </button>
    </aside>
  );
}
