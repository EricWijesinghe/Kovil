import { useCallback, useEffect, useState } from "react";
import { backing } from "../i18n/localeChoice";

export const DISPLAY_PREFS_KEY = "kovil.displayPrefs.v1";
export type SizeSystem = "CM" | "IN";
/** KRW is the settlement currency; the others only change how prices are displayed. */
export const DISPLAY_CURRENCIES = ["KRW", "USD", "VND", "CNY", "JPY", "MXN"] as const;
export type DisplayCurrency = (typeof DISPLAY_CURRENCIES)[number];
export interface DisplayPrefs {
  currency: DisplayCurrency;
  sizeSystem: SizeSystem;
}

export const DEFAULT_DISPLAY_PREFS: DisplayPrefs = { currency: "KRW", sizeSystem: "CM" };

const isCurrency = (v: unknown): v is DisplayCurrency => (DISPLAY_CURRENCIES as readonly unknown[]).includes(v);

/** Pure: tolerates corrupt or partial storage by falling back per field. Legacy `showUsd: true` reads as USD. */
export function parseDisplayPrefs(raw: string | null): DisplayPrefs {
  if (!raw) return DEFAULT_DISPLAY_PREFS;
  try {
    const v = JSON.parse(raw) as Partial<Record<string, unknown>>;
    const legacyUsd = v.showUsd === true ? "USD" : DEFAULT_DISPLAY_PREFS.currency;
    return {
      currency: isCurrency(v.currency) ? v.currency : legacyUsd,
      sizeSystem: v.sizeSystem === "IN" || v.sizeSystem === "CM" ? v.sizeSystem : DEFAULT_DISPLAY_PREFS.sizeSystem,
    };
  } catch {
    return DEFAULT_DISPLAY_PREFS;
  }
}

export const readDisplayPrefs = (): DisplayPrefs => parseDisplayPrefs(backing().getItem(DISPLAY_PREFS_KEY));

// Every mounted hook re-reads storage after a write, so two screens never show different values.
const subscribers = new Set<() => void>();

/** Returns the current prefs and an updater that merges a patch, persists it and notifies all readers. */
export function useDisplayPrefs(): [DisplayPrefs, (patch: Partial<DisplayPrefs>) => void] {
  const [prefs, setPrefs] = useState<DisplayPrefs>(readDisplayPrefs);
  useEffect(() => {
    const sync = () => setPrefs(readDisplayPrefs());
    subscribers.add(sync);
    return () => {
      subscribers.delete(sync);
    };
  }, []);
  const update = useCallback((patch: Partial<DisplayPrefs>) => {
    backing().setItem(DISPLAY_PREFS_KEY, JSON.stringify({ ...readDisplayPrefs(), ...patch }));
    subscribers.forEach((sync) => sync());
  }, []);
  return [prefs, update];
}
