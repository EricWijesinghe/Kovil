import { useState } from "react";
import { LaunchAdModal } from "./LaunchAdModal";
import { useLaunchAd } from "./useLaunchAd";

/** Mounts once under the providers. Renders nothing unless the cold-start fetch returned a creative. */
export function LaunchAdBridge() {
  const ad = useLaunchAd();
  const [closed, setClosed] = useState(false);
  if (!ad || closed) return null;
  return <LaunchAdModal ad={ad} onDone={() => setClosed(true)} />;
}
