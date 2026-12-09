// Pure PWA helpers: open-in-app banner snooze, referral capture window, app deep link.
export const OPEN_APP_SNOOZE_MS = 7 * 24 * 60 * 60 * 1000;
export const REFERRAL_TTL_MS = 30 * 24 * 60 * 60 * 1000;
export const OPEN_APP_KEY = "kovil.openApp.dismissedAt";
export const REFERRAL_KEY = "kovil.referral";

const REFERRAL_CODE = /^[A-Z0-9]{4,16}$/;

/** Banner stays hidden for 7 days after the user closes it. */
export function shouldShowOpenApp(dismissedAt: string | null, now: number): boolean {
  if (dismissedAt === null) return true;
  const at = Number(dismissedAt);
  return !Number.isFinite(at) || now - at >= OPEN_APP_SNOOZE_MS;
}

/** Serialized referral record, valid for 30 days. Invalid codes are rejected at the boundary. */
export function encodeReferral(code: string, now: number): string | null {
  if (!REFERRAL_CODE.test(code)) return null;
  return JSON.stringify({ code, savedAt: now });
}

export function decodeReferral(raw: string | null, now: number): string | null {
  if (raw === null) return null;
  try {
    const parsed: unknown = JSON.parse(raw);
    if (typeof parsed !== "object" || parsed === null) return null;
    const { code, savedAt } = parsed as { code?: unknown; savedAt?: unknown };
    if (typeof code !== "string" || typeof savedAt !== "number") return null;
    if (!REFERRAL_CODE.test(code) || now - savedAt >= REFERRAL_TTL_MS) return null;
    return code;
  } catch {
    return null;
  }
}

/** Native app route for a product, handled by the Expo scheme in apps/customer. */
export function appProductLink(productId: string): string {
  return `kovil://product/${encodeURIComponent(productId)}`;
}

/** iOS Safari has no install prompt, so the install screen shows manual steps. */
export function isIosSafari(userAgent: string): boolean {
  return /iPhone|iPad|iPod/.test(userAgent) && /Safari/.test(userAgent) && !/CriOS|FxiOS|EdgiOS/.test(userAgent);
}

export const VISITS_KEY = "kovil.visits";
export const ADD_HOME_DISMISS_KEY = "kovil.addHome.dismissedAt";

/** Visit count from storage; anything unparseable counts as no visits. */
export function parseVisits(raw: string | null): number {
  const n = Number(raw);
  return Number.isInteger(n) && n >= 0 ? n : 0;
}

/** Add-to-home guidance from the second visit on, never inside the installed app, never after dismissal. */
export function shouldPromptAddToHome(visits: number, dismissed: boolean, standalone: boolean): boolean {
  return visits >= 2 && !dismissed && !standalone;
}
