import { useEffect, useState } from "react";
import { apiRequest } from "../api/client";
import { parseFxRates, type FxRates } from "./fxMath";

let shared: Promise<FxRates> | null = null;

/** One request per app session. A failure yields no rates and the next mount retries. */
const loadFxRates = (): Promise<FxRates> => {
  shared ??= apiRequest<unknown>("/v1/fx/rates")
    .then(parseFxRates)
    .catch(() => {
      shared = null;
      return {};
    });
  return shared;
};

/** Rates for display only; empty until loaded or when the feed is unavailable. */
export function useFxRates(): FxRates {
  const [rates, setRates] = useState<FxRates>({});
  useEffect(() => {
    let live = true;
    void loadFxRates().then((r) => { if (live) setRates(r); });
    return () => { live = false; };
  }, []);
  return rates;
}
