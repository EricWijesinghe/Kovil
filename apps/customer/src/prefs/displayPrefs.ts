import { useCallback, useState } from "react";
import { backing } from "../i18n/localeChoice";
import { DISPLAY_CURRENCIES, type DisplayCurrency } from "../fx/fxMath";

export const DISPLAY_PREFS_KEY = "kovil.displayPrefs.v1";
export type SizeSystem = "CM" | "IN";
export interface DisplayPrefs {
  /** Prices stay in KRW (the only settlement currency); this is the customer's chosen second currency. */
  currency: DisplayCurrency;
  sizeSystem: SizeSystem;
}

export const DEFAULT_DISPLAY_PREFS: DisplayPrefs = { currency: "USD", sizeSystem: "CM" };

/** Pure: tolerates corrupt or partial storage by falling back per field. */
export function parseDisplayPrefs(raw: string | null): DisplayPrefs {
  if (!raw) return DEFAULT_DISPLAY_PREFS;
  try {
    const v = JSON.parse(raw) as Partial<Record<keyof DisplayPrefs, unknown>>;
    return {
      currency: DISPLAY_CURRENCIES.find((c) => c === v.currency) ?? DEFAULT_DISPLAY_PREFS.currency,
      sizeSystem: v.sizeSystem === "IN" || v.sizeSystem === "CM" ? v.sizeSystem : DEFAULT_DISPLAY_PREFS.sizeSystem,
    };
  } catch {
    return DEFAULT_DISPLAY_PREFS;
  }
}

export const readDisplayPrefs = (): DisplayPrefs => parseDisplayPrefs(backing().getItem(DISPLAY_PREFS_KEY));

/** Returns a new object each time; the caller's copy is never mutated. */
export function useDisplayPrefs(): [DisplayPrefs, (patch: Partial<DisplayPrefs>) => void] {
  const [prefs, setPrefs] = useState<DisplayPrefs>(readDisplayPrefs);
  const update = useCallback((patch: Partial<DisplayPrefs>) => {
    setPrefs((prev) => {
      const next = { ...prev, ...patch };
      backing().setItem(DISPLAY_PREFS_KEY, JSON.stringify(next));
      return next;
    });
  }, []);
  return [prefs, update];
}
