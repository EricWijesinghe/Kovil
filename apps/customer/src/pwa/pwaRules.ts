// Pure rules for the app PWA (Expo web build): open-in-app band and Add to Home Screen sheet (c-pwa-product, c-pwa-a2hs).
export const OPEN_APP_SNOOZE_MS = 7 * 24 * 60 * 60 * 1000;
export const OPEN_APP_KEY = "kovil.app.openApp.dismissedAt";
export const VISITS_KEY = "kovil.app.visits";
export const VISIT_SESSION_KEY = "kovil.app.visitCounted";
export const ADD_HOME_DISMISS_KEY = "kovil.app.addHome.dismissed";
export const VISIT_PROMPT_FROM = 2;

const PRODUCT_ROUTE = /^\/product\/([^/]+)\/?$/;

/** The band stays hidden for 7 days after the user closes it. */
export function shouldShowOpenApp(dismissedAt: string | null, now: number): boolean {
  if (dismissedAt === null) return true;
  const at = Number(dismissedAt);
  return !Number.isFinite(at) || now - at >= OPEN_APP_SNOOZE_MS;
}

/** Product id when the current web path is a product page; the band shows there only. */
export function openAppProductId(pathname: string): string | null {
  return PRODUCT_ROUTE.exec(pathname)?.[1] ?? null;
}

/** Native app route for a product (Expo scheme `kovil`). */
export const appProductLink = (productId: string): string => `kovil://product/${encodeURIComponent(productId)}`;

export const isMobileWeb = (userAgent: string): boolean => /Android|iPhone|iPad|iPod|Mobile/i.test(userAgent);

/** iOS Safari has no install prompt, so the sheet shows the manual Share → Add to Home Screen steps. */
export const isIosSafari = (userAgent: string): boolean =>
  /iPhone|iPad|iPod/.test(userAgent) && /Safari/.test(userAgent) && !/CriOS|FxiOS|EdgiOS/.test(userAgent);

/** Visit count after this page load; a visit is counted once per browser session. */
export function nextVisitCount(stored: string | null, countedThisSession: boolean): number {
  const n = Number(stored);
  const prev = Number.isInteger(n) && n >= 0 ? n : 0;
  return countedThisSession ? Math.max(prev, 1) : prev + 1;
}

export interface AddToHomeContext {
  mobileWeb: boolean;
  standalone: boolean;
  dismissed: boolean;
  visits: number;
  firstOrderJustPlaced: boolean;
}

/** Second visit or right after the first order, mobile web only, never inside the installed app. */
export function shouldOfferAddToHome(c: AddToHomeContext): boolean {
  if (!c.mobileWeb || c.standalone) return false;
  if (c.firstOrderJustPlaced) return true;
  return !c.dismissed && c.visits >= VISIT_PROMPT_FROM;
}
