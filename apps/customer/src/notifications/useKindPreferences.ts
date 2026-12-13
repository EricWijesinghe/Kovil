import { useCallback, useEffect, useState } from "react";
import { listNotificationKinds, setNotificationKind } from "../api/commerce";
import type { KindPreference } from "../api/commerceTypes";
import { type KindGroup, mergeKinds } from "./kinds";

export type KindState =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; items: KindPreference[]; saveFailed: boolean };

/** Per-kind inbox switches. A group toggle writes each of its kinds, then re-syncs from the saved rows. */
export function useKindPreferences(token: string | undefined) {
  const [state, setState] = useState<KindState>({ status: "loading" });
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    listNotificationKinds(token)
      .then((res) => setState({ status: "ready", items: res.items, saveFailed: false }))
      .catch(() => setState({ status: "error" }));
  }, [token]);

  useEffect(load, [load]);

  const toggle = (group: KindGroup, enabled: boolean) => {
    if (!token || busy || state.status !== "ready") return;
    setBusy(true);
    Promise.all(group.kinds.map((kind) => setNotificationKind(token, kind, enabled)))
      .then((saved) =>
        setState((s) => (s.status === "ready" ? { ...s, items: mergeKinds(s.items, saved), saveFailed: false } : s)),
      )
      .catch(() => setState((s) => (s.status === "ready" ? { ...s, saveFailed: true } : s)))
      .finally(() => setBusy(false));
  };

  return { state, busy, reload: load, toggle };
}
