// Pure launch-ad rules: no React Native imports, so vitest covers them in node.

export const LAUNCH_TIMEOUT_MS = 800;
export const LAUNCH_OPT_OUT_STORE = "kovil.launchAd.hiddenOn.v1";
const CHECKOUT_ROUTE = /^\/checkout(\/|$)/;

export interface LaunchResponse {
  adId: string;
  mediaKind: "IMAGE" | "VIDEO";
  mediaUrl: string;
  ctaDeepLink: string | null;
  countdownSeconds: number;
}

/** Never shown inside a checkout flow, whether reached by navigation or by a deep link. */
export function isCheckoutRoute(pathname: string): boolean {
  return CHECKOUT_ROUTE.test(pathname);
}

/** Local calendar day as YYYY-MM-DD. Drives the "don't show today" toggle. */
export function dayKey(now: Date): string {
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

export function isHiddenToday(storedKey: string | null, now: Date): boolean {
  return storedKey === dayKey(now);
}

/** Seconds left before skip enables, never negative. */
export function secondsRemaining(shownAtMs: number, nowMs: number, countdownSeconds: number): number {
  const elapsed = Math.floor((nowMs - shownAtMs) / 1000);
  return Math.max(0, countdownSeconds - elapsed);
}

/** Only https media and kovil:// deep links are rendered; anything else is dropped. */
export function isSafeCreative(ad: LaunchResponse): boolean {
  const media = /^https:\/\/\S+$/.test(ad.mediaUrl);
  const cta = ad.ctaDeepLink === null || /^kovil:\/\/\S+$/.test(ad.ctaDeepLink);
  return media && cta && ad.mediaKind === "IMAGE";
}

export interface LaunchQuery {
  locale: string;
  platform: "IOS" | "ANDROID" | "WEB";
  appVersion?: string;
  deviceId: string;
  installedAt: string;
}

export function launchPath(q: LaunchQuery): string {
  const params = new URLSearchParams({
    locale: q.locale,
    platform: q.platform,
    deviceId: q.deviceId,
    installedAt: q.installedAt,
  });
  if (q.appVersion) params.set("appVersion", q.appVersion);
  return `/v1/ads/launch?${params.toString()}`;
}
