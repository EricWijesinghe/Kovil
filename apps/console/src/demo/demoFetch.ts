import type { Role } from "../auth/policy";
import * as F from "./fixtures";
import { DEMO_HEALTH, demoCapabilities, demoRegistry } from "./settingsFixtures";
import { clearDemoRole, demoRole } from "./session";

// Demo transport: answers console API calls from fixtures. Only compiled into VITE_DEMO builds (see transport.ts).

type Result = { status: number; body?: unknown };
/** `captured` is the first path group of the matching route (an id), or "". */
type Handler = (role: Role, captured: string) => Result;

const ok = (body: unknown): Result => ({ status: 200, body });

const DEMO_POINT_POLICY = { reviewTextPoints: 100, reviewPhotoPoints: 500, ootdPoints: 1000, commentPoints: 10, commentDailyMax: 10, validityMonths: 12 };
const none: Result = { status: 204 };
const denied: Result = { status: 401, body: { code: "UNAUTHENTICATED" } };

/** Unknown GETs get an empty page so no demo screen crashes on a route not yet modelled. */
const fallback: Handler = () => ok({ items: [], nextCursor: null });

const reviewDetail = (id: string): Result => ok(id === F.REVIEW_DETAIL.id ? F.REVIEW_DETAIL : { ...F.REVIEW_DETAIL, id });

const adminRoutes: Array<[RegExp, Handler]> = [
  [/^\/v1\/me\/capabilities$/, (role) => ok(demoCapabilities(role))],
  [/^\/v1\/admin\/settings\/registry$/, () => ok(demoRegistry())],
  [/^\/v1\/admin\/settings\/groups\/[^/]+$/, () => ok({ dryRun: false, changes: [] })],
  [/^\/v1\/admin\/settings\/schedule$/, () => ok([])],
  [/^\/v1\/admin\/settings\/[^/]+\/history$/, () => ok([])],
  [/^\/v1\/admin\/settings\/[^/]+\/rollback$/, () => ok({ dryRun: false, changes: [] })],
  [/^\/v1\/admin\/system\/health$/, () => ok(DEMO_HEALTH)],
  [/^\/v1\/me\/dashboard\/layout$/, () => ok({ widgetIds: [] })],
  [/^\/v1\/admin\/me$/, (role) => ok(F.DEMO_ME[role as "STAFF" | "ADMIN" | "DEVELOPER"])],
  [/^\/v1\/me\/permissions$/, (role) => ok({ roles: [role], permissions: F.GRANTED_PERMISSIONS[role as "STAFF"] })],
  [/^\/v1\/admin\/kpis$/, () => ok(F.KPIS)],
  [/^\/v1\/admin\/products\/review$/, () => ok(F.REVIEW_PAGE)],
  [/^\/v1\/admin\/products\/([^/]+)$/, (_role, id) => reviewDetail(decodeURIComponent(id))],
  [/^\/v1\/admin\/sellers$/, () => ok(F.DEMO_SELLERS_PAGE)],
  [/^\/v1\/admin\/sellers\/[^/]+\/kyc$/, () => ok(F.SELLER_KYC)],
  [/^\/v1\/admin\/orders$/, () => ok(F.DEMO_ORDERS_PAGE)],
  [/^\/v1\/admin\/orders\/anomalies$/, () => ok([])],
  [/^\/v1\/admin\/orders\/anomalies\/summary$/, () => ok({ counts: { MISSING_ENTRY: 0, NOT_COLLECTED_48H: 0, DELIVERED_NO_COLLECTION: 0, DUPLICATE_TRACKING: 0 }, total: 0 })],
  [/^\/v1\/admin\/points\/policy$/, () => ok(DEMO_POINT_POLICY)],
  [/^\/v1\/admin\/points\/totals$/, () => ok({ month: "2026-12", issued: 4812300, used: 2104900, expiredOrReclaimed: 188400 })],
  [/^\/v1\/admin\/points\/members\/([^/]+)$/, (_role, id) => ok({ userId: Number(id), balance: 1000, owed: 0, entries: [] })],
  [/^\/v1\/admin\/users$/, () => ok(F.DEMO_USERS_PAGE)],
  [/^\/v1\/admin\/audit-logs$/, () => ok(F.DEMO_AUDIT_PAGE)],
  [/^\/v1\/admin\/settings$/, () => ok(F.SETTINGS)],
  [/^\/v1\/admin\/payouts$/, () => ok(F.PAYOUTS)],
  [/^\/v1\/admin\/fraud\/reviews$/, () => ok(F.FRAUD_REVIEWS)],
  [/^\/v1\/admin\/settlement\/reconciliation$/, () => ok(F.RECON)],
  [/^\/v1\/admin\/settlement\/recon-breaks$/, () => ok(F.RECON_BREAKS)],
  [/^\/v1\/admin\/returns$/, () => ok(F.RETURNS)],
  [/^\/v1\/admin\/analytics\/funnel$/, () => ok(F.FUNNEL)],
  [/^\/v1\/admin\/content\/pages$/, () => ok(F.PAGES)],
  [/^\/v1\/admin\/content\/pages\/([^/]+)$/, (_role, id) => ok(F.PAGES.find((p) => p.id === id) ?? F.PAGES[0])],
  [/^\/v1\/admin\/feature-flags$/, () => ok(F.FLAGS)],
  [/^\/v1\/admin\/coupons$/, () => ok(F.COUPONS)],
  // List screens call `.map` on these, so they must return arrays, not the generic page fallback.
  [/^\/v1\/admin\/deals$/, () => ok([])],
  [/^\/v1\/admin\/support\/tickets$/, () => ok([])],
  [/^\/v1\/admin\/seller-coupons$/, () => ok([])],
  [/^\/v1\/admin\/orders\/anomalies$/, () => ok([])],
  [/^\/v1\/admin\/payments\/(exceptions|virtual-accounts)$/, () => ok([])],
  [/^\/v1\/admin\/refunds$/, () => ok([])],
  [/^\/v1\/admin\/review-reports$/, () => ok(F.DEMO_REPORTS_PAGE)],
  [/^\/v1\/admin\/seller-applications$/, () => ok(F.DEMO_APPLICATIONS_PAGE)],
  [/^\/v1\/admin\/trust\/reports$/, () => ok(F.TRUST_REPORTS)],
  [/^\/v1\/admin\/trust\/sanctions$/, () => ok(F.TRUST_SANCTIONS)],
  [/^\/v1\/admin\/trust\/takedowns$/, () => ok(F.TAKEDOWNS)],
  [/^\/v1\/admin\/media$/, () => ok(F.MEDIA_QUEUE)],
  [/^\/v1\/admin\/media\/([^/]+)$/, (_role, id) => ok(F.MEDIA_QUEUE.find((m) => m.id === id) ?? F.MEDIA_QUEUE[0])],
  [/^\/v1\/admin\/media\/([^/]+)\/decision$/, (_role, id) => ok(F.MEDIA_QUEUE.find((m) => m.id === id) ?? F.MEDIA_QUEUE[0])],
  [/^\/v1\/admin\/users\/search$/, () => ok(F.USER_SEARCH)],
  [/^\/v1\/admin\/users\/([^/]+)\/support-view$/, (_role, id) => ok({ ...F.SUPPORT_VIEW, id: decodeURIComponent(id) })],
  [/^\/v1\/admin\/users\/[^/]+\/pii-reveal$/, () => ok(F.PII_REVEAL)],
  [/^\/v1\/admin\/auth\/logout$/, () => none],
];

function dispatch(path: string, role: Role): Result {
  for (const [re, handler] of adminRoutes) {
    const match = re.exec(path);
    if (match) return handler(role, match[1] ?? "");
  }
  return fallback(role, "");
}

const json = (result: Result): Response =>
  result.status === 204
    ? new Response(null, { status: 204 })
    : new Response(JSON.stringify(result.body ?? {}), { status: result.status, headers: { "Content-Type": "application/json" } });

/** Returns a fetch-compatible function. Unauthenticated (no demo role) requests get 401 so the login page renders. */
export function createDemoFetch(): typeof fetch {
  return async (input) => {
    const url = new URL(typeof input === "string" ? input : input instanceof URL ? input.href : input.url, window.location.origin);
    if (url.pathname === "/v1/admin/auth/logout") clearDemoRole();
    const role = demoRole();
    if (role === null) return json(denied);
    return json(dispatch(url.pathname, role));
  };
}
