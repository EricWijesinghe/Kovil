import { useEffect, useSyncExternalStore } from "react";
import { appLive } from "../../config/live";
import { SELLER_PHASE2_FLAG } from "../shell/nav";

/** True when the developer console turned on the phase-2 seller sections. Off until the public config arrives. */
export function useSellerPhase2(): boolean {
  useEffect(() => {
    // A failed refresh keeps the last snapshot (or none: phase 2 stays hidden).
    appLive.refresh().catch(() => undefined);
  }, []);
  const doc = useSyncExternalStore(appLive.subscribe, appLive.getSnapshot, () => null);
  return doc?.flags[SELLER_PHASE2_FLAG] ?? false;
}
