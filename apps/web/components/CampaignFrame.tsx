"use client";

import { useEffect, useRef, useState } from "react";
import { parseFrameMessage } from "@/lib/campaign-bridge";
import { trackEvent } from "@/lib/analytics";

// Sandbox has no allow-scripts and no allow-same-origin (ADR-035). Origin is checked on every message.
const SANDBOX = "allow-popups allow-popups-to-escape-sandbox";

export function CampaignFrame({ src, title, campaign }: { src: string; title: string; campaign: string }) {
  const ref = useRef<HTMLIFrameElement>(null);
  const [height, setHeight] = useState(360);

  useEffect(() => {
    const expectedOrigin = new URL(src).origin;
    const onMessage = (event: MessageEvent) => {
      if (event.origin !== expectedOrigin || event.source !== ref.current?.contentWindow) return;
      const msg = parseFrameMessage(event.data);
      if (!msg) return;
      if (msg.type === "height" && msg.value !== undefined) setHeight(msg.value);
      if (msg.type === "click") trackEvent("campaign_click", { campaign });
      if (msg.type === "impression") trackEvent("campaign_impression", { campaign });
    };
    window.addEventListener("message", onMessage);
    return () => window.removeEventListener("message", onMessage);
  }, [src, campaign]);

  return <iframe ref={ref} src={src} title={title} sandbox={SANDBOX} height={height} loading="lazy" className="k-frame" />;
}
