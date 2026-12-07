import { useCallback, useEffect, useState } from "react";
import {
  getNotificationPreferences, listMyConsents, setMarketingConsent, updateNotificationPreferences,
} from "../api/commerce";
import type { Consent, NotificationPreferences, NotifyChannels } from "../api/commerceTypes";
import { noticeVersion } from "./prefs";

export type SettingsState =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; prefs: NotificationPreferences; consents: Consent[]; saveFailed: boolean };

type ChannelPatch = { serviceChannels?: NotifyChannels; marketingChannels?: NotifyChannels };

/** Loads preferences and consent history; every change re-syncs from the server response. */
export function useNotificationSettings(token: string | undefined) {
  const [state, setState] = useState<SettingsState>({ status: "loading" });
  const [busy, setBusy] = useState(false);

  const refresh = useCallback(async () => {
    if (!token) throw new Error("NO_SESSION");
    const [prefs, consents] = await Promise.all([getNotificationPreferences(token), listMyConsents(token)]);
    setState({ status: "ready", prefs, consents: consents.items, saveFailed: false });
  }, [token]);

  const load = useCallback(() => {
    setState({ status: "loading" });
    refresh().catch(() => setState({ status: "error" }));
  }, [refresh]);

  useEffect(load, [load]);

  const save = async (action: () => Promise<void>) => {
    setBusy(true);
    try {
      await action();
    } catch {
      setState((s) => (s.status === "ready" ? { ...s, saveFailed: true } : s));
    } finally {
      setBusy(false);
    }
  };

  const patchChannels = (patch: ChannelPatch) => {
    if (!token || busy) return;
    void save(async () => {
      const prefs = await updateNotificationPreferences(token, patch);
      setState((s) => (s.status === "ready" ? { ...s, prefs, saveFailed: false } : s));
    });
  };

  const changeMarketing = (granted: boolean) => {
    if (!token || busy || state.status !== "ready") return;
    const version = noticeVersion(state.consents);
    void save(async () => {
      await setMarketingConsent(token, granted, version);
      await refresh();
    });
  };

  return { state, busy, reload: load, patchChannels, changeMarketing };
}
