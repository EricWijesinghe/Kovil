import { useState } from "react";

/** Runs one seller mutation at a time; flags failure instead of throwing into the UI. */
export function useSellerAction(onDone: () => void) {
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const run = async (action: () => Promise<unknown>) => {
    setBusy(true);
    setFailed(false);
    try {
      await action();
      onDone();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return { busy, failed, run };
}
