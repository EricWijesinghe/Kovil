import { useEffect, useState } from "react";
import { API_BASE_URL } from "../api/config";
import { fetchHomeBanner, recordAdEvent } from "./adApi";
import type { BannerCreative } from "./banner";

// One anonymous id per app session; the ads service uses it only for frequency capping.
const ANON_ID = globalThis.crypto.randomUUID();

/** Served HOME_BANNER creative, or null (show fallback art). Records one impression per served creative. */
export function useHomeBanner(locale: string): BannerCreative | null {
  const [banner, setBanner] = useState<BannerCreative | null>(null);

  useEffect(() => {
    if (!API_BASE_URL) return;
    let live = true;
    fetchHomeBanner(locale, ANON_ID)
      .then((b) => { if (live) setBanner(b); })
      // Ad outage, 204 or 429 must never block browsing: the fallback art is the designed state.
      .catch(() => { if (live) setBanner(null); });
    return () => { live = false; };
  }, [locale]);

  useEffect(() => {
    if (!banner) return;
    // Analytics are best-effort; a lost impression must not surface as a UI error.
    recordAdEvent(banner.serveId, "IMPRESSION").catch(() => undefined);
  }, [banner]);

  return banner;
}
