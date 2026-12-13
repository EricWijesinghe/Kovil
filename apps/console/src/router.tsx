import { lazy, type ComponentType } from "react";
import { createRootRoute, createRoute, createRouter, redirect, type RouteComponent } from "@tanstack/react-router";
import { QueryClient } from "@tanstack/react-query";
import { Shell } from "./ui/Shell";
import { sessionQueryOptions, useSessionQuery } from "./auth/useSession";
import { isConsoleRole, type ScreenKey } from "./auth/policy";
import { loadPermissions } from "./auth/usePermissions";
import { SCREEN_PERMISSION, screenAllowed } from "./auth/routeGuard";
import { errorMessage } from "./api/errors";
import { Failed, Loading } from "./ui/primitives";
import { LoginPage } from "./auth/LoginPage";
import { t } from "./i18n/useT";
import { COUPONS_POINTS_TABS, type CouponsPointsTab } from "./screens/couponsPointsTabs";

/** Route-level code split: each screen loads as its own chunk; named exports map to `default` for React.lazy. */
const lazyScreen = <M extends object, K extends keyof M>(load: () => Promise<M>, name: K) =>
  lazy(() => load().then((m) => ({ default: m[name] as ComponentType })));

const DashboardScreen = lazyScreen(() => import("./screens/Dashboard"), "DashboardScreen");
const SecurityScreen = lazyScreen(() => import("./screens/Security"), "SecurityScreen");
const ReviewQueueScreen = lazyScreen(() => import("./screens/Review"), "ReviewQueueScreen");
const ReviewDetailScreen = lazyScreen(() => import("./screens/Review"), "ReviewDetailScreen");
const TodayProductsScreen = lazyScreen(() => import("./screens/TodayProducts"), "TodayProductsScreen");
const SellersScreen = lazyScreen(() => import("./screens/Sellers"), "SellersScreen");
const SellerDetailScreen = lazyScreen(() => import("./screens/SellerDetail"), "SellerDetailScreen");
const OrdersScreen = lazyScreen(() => import("./screens/Orders"), "OrdersScreen");
const OrderSearchScreen = lazyScreen(() => import("./screens/OrderSearch"), "OrderSearchScreen");
const CouponsPointsScreen = lazy(() => import("./screens/CouponsPoints").then((m) => ({ default: m.CouponsPointsScreen })));
const CommunityScreen = lazyScreen(() => import("./screens/Community"), "CommunityScreen");
const UsersScreen = lazyScreen(() => import("./screens/Users"), "UsersScreen");
const AdminAccountsScreen = lazyScreen(() => import("./screens/AdminAccounts"), "AdminAccountsScreen");
const AuditScreen = lazyScreen(() => import("./screens/Audit"), "AuditScreen");
const SettingsCategoryScreen = lazyScreen(() => import("./screens/Settings"), "SettingsCategoryScreen");
const SettingsScreen = lazyScreen(() => import("./screens/Settings"), "SettingsScreen");
const HealthScreen = lazyScreen(() => import("./screens/Health"), "HealthScreen");
const PayoutsScreen = lazyScreen(() => import("./screens/Payouts"), "PayoutsScreen");
const FinanceScreen = lazyScreen(() => import("./screens/Finance"), "FinanceScreen");
const SettlementScreen = lazyScreen(() => import("./screens/Settlement"), "SettlementScreen");
const FeesScreen = lazyScreen(() => import("./screens/Fees"), "FeesScreen");
const ReviewReportsScreen = lazyScreen(() => import("./screens/ReviewReports"), "ReviewReportsScreen");
const SellerApplicationsScreen = lazyScreen(() => import("./screens/SellerApplications"), "SellerApplicationsScreen");
const ReturnsScreen = lazyScreen(() => import("./screens/Returns"), "ReturnsScreen");
const DealManagerScreen = lazyScreen(() => import("./deals/DealManagerScreen"), "DealManagerScreen");
const RecoSettingsScreen = lazyScreen(() => import("./reco/RecoSettingsScreen"), "RecoSettingsScreen");
const SupportQueueScreen = lazyScreen(() => import("./support/SupportQueueScreen"), "SupportQueueScreen");
const CmsPagesScreen = lazyScreen(() => import("./screens/cms/CmsPagesScreen"), "CmsPagesScreen");
const CmsPageEditorScreen = lazyScreen(() => import("./screens/cms/CmsPageEditorScreen"), "CmsPageEditorScreen");
const FunnelScreen = lazyScreen(() => import("./screens/analytics/FunnelScreen"), "FunnelScreen");
const LanguagesScreen = lazyScreen(() => import("./screens/analytics/LanguagesScreen"), "LanguagesScreen");
const ReconBreaksScreen = lazyScreen(() => import("./screens/ReconBreaks"), "ReconBreaksScreen");
const FlagsScreen = lazyScreen(() => import("./screens/Flags"), "FlagsScreen");
const FraudReviewScreen = lazyScreen(() => import("./screens/FraudReview"), "FraudReviewScreen");
const OpsBriefScreen = lazyScreen(() => import("./screens/OpsBrief"), "OpsBriefScreen");
const TrustQueueScreen = lazyScreen(() => import("./trust/TrustQueueScreen"), "TrustQueueScreen");
const TakedownQueueScreen = lazyScreen(() => import("./trust/TakedownQueueScreen"), "TakedownQueueScreen");
const MediaModerationScreen = lazyScreen(() => import("./media/MediaModerationScreen"), "MediaModerationScreen");
const UserLookupScreen = lazyScreen(() => import("./userLookup/UserLookupScreen"), "UserLookupScreen");
const IntegrationsScreen = lazyScreen(() => import("./settings/integrations/IntegrationsScreen"), "IntegrationsScreen");
const ChatEscalationScreen = lazyScreen(() => import("./chat/ChatEscalationScreen"), "ChatEscalationScreen");
const ChatThreadScreen = lazyScreen(() => import("./chat/ChatThreadScreen"), "ChatThreadScreen");
const ClaimScreen = lazyScreen(() => import("./claims/ClaimScreen"), "ClaimScreen");

function Root() {
  const session = useSessionQuery();
  if (session.isError) {
    return (
      <main className="console-canvas flex min-h-dvh items-center justify-center p-6">
        <div className="w-full max-w-sm">
          <Failed message={errorMessage(session.error)} retryLabel={t("c.retry")} onRetry={() => void session.refetch()} />
        </div>
      </main>
    );
  }
  if (session.data === undefined) return <Loading label={t("c.loading")} />;
  const me = session.data && isConsoleRole(session.data.role) ? session.data : null;
  if (me === null) return <LoginPage />;
  return <Shell me={me} />;
}

const rootRoute = createRootRoute({ component: Root });

export const queryClient = new QueryClient({ defaultOptions: { queries: { staleTime: 15_000, retry: 1 } } });

/** Route guard from the session and /v1/me/permissions; a denied screen redirects home. Gate stays as a second check. */
const screenGuard = (key: ScreenKey) => async () => {
  const me = await queryClient.ensureQueryData(sessionQueryOptions);
  // Signed out or non-console: Root renders LoginPage, so no redirect (redirecting to "/" would loop).
  if (!me || !isConsoleRole(me.role)) return;
  const perms = SCREEN_PERMISSION[key] === undefined ? undefined : await loadPermissions(queryClient);
  if (!screenAllowed(key, me.role, perms)) throw redirect({ to: "/" });
};

const route = <P extends string>(path: P, component: RouteComponent, key: ScreenKey) =>
  createRoute({ getParentRoute: () => rootRoute, path, component, beforeLoad: screenGuard(key) });

/** `?tab=` deep link for the finance screen (discretionary approvals). */
const tabSearch = (search: Record<string, unknown>): { tab?: string } =>
  typeof search.tab === "string" ? { tab: search.tab } : {};

/** Search params carry `?key=` deep links from the health page and the Ctrl+K palette. */
const keySearch = (search: Record<string, unknown>): { key?: string } =>
  typeof search.key === "string" ? { key: search.key } : {};

const financeRoute = createRoute({ getParentRoute: () => rootRoute, path: "/finance", component: FinanceScreen, validateSearch: tabSearch, beforeLoad: screenGuard("finance") });

const settingsRoute = createRoute({ getParentRoute: () => rootRoute, path: "/settings", component: SettingsScreen, validateSearch: keySearch, beforeLoad: screenGuard("settings") });
// Static path, listed before the dynamic `/settings/$group` so it wins.
const settingsIntegrationsRoute = createRoute({ getParentRoute: () => rootRoute, path: "/settings/integrations", component: IntegrationsScreen, beforeLoad: screenGuard("settings") });
const settingsCategoryRoute = createRoute({ getParentRoute: () => rootRoute, path: "/settings/$group", component: SettingsCategoryScreen, validateSearch: keySearch, beforeLoad: screenGuard("settings") });

/** Order search takes an optional `?q=` from the invoice monitor search bar. */
const orderSearchParams = (search: Record<string, unknown>): { q?: string } =>
  typeof search.q === "string" ? { q: search.q } : {};
const orderSearchRoute = createRoute({ getParentRoute: () => rootRoute, path: "/orders/search", component: OrderSearchScreen, validateSearch: orderSearchParams, beforeLoad: screenGuard("orders") });

/** One 쿠폰·포인트 screen; ?tab= picks the panel. Old coupon and points paths redirect to it. */
const couponsPointsRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: "/coupons-points",
  validateSearch: (search: Record<string, unknown>): { tab: CouponsPointsTab } => ({
    tab: COUPONS_POINTS_TABS.find((k) => k === search.tab) ?? "coupons",
  }),
  component: function CouponsPointsRoute() {
    const { tab } = couponsPointsRoute.useSearch();
    const navigate = couponsPointsRoute.useNavigate();
    return <CouponsPointsScreen tab={tab} onTab={(next) => void navigate({ search: { tab: next } })} />;
  },
  beforeLoad: screenGuard("coupons"),
});
const legacyRedirect = (path: string, tab: CouponsPointsTab) =>
  createRoute({
    getParentRoute: () => rootRoute,
    path,
    beforeLoad: () => {
      throw redirect({ to: "/coupons-points", search: { tab } });
    },
  });

const routeTree = rootRoute.addChildren([
  couponsPointsRoute,
  legacyRedirect("/promo/coupons", "coupons"),
  legacyRedirect("/points", "points"),
  route("/", DashboardScreen, "dashboard"),
  route("/review", ReviewQueueScreen, "review"),
  route("/products/today", TodayProductsScreen, "review"),
  route("/security", SecurityScreen, "security"),
  route("/review/$id", ReviewDetailScreen, "review"),
  route("/sellers", SellersScreen, "sellers"),
  route("/sellers/$id", SellerDetailScreen, "sellers"),
  route("/orders", OrdersScreen, "orders"),
  orderSearchRoute,
  route("/community", CommunityScreen, "community"),
  route("/review-reports", ReviewReportsScreen, "reviewReports"),
  route("/seller-applications", SellerApplicationsScreen, "sellerApplications"),
  route("/returns", ReturnsScreen, "returns"),
  route("/cms/pages", CmsPagesScreen, "cms"),
  route("/cms/pages/$id", CmsPageEditorScreen, "cms"),
  route("/payouts", PayoutsScreen, "payouts"),
  financeRoute,
  route("/settlement", SettlementScreen, "finance"),
  route("/fees", FeesScreen, "fees"),
  route("/funnel", FunnelScreen, "funnel"),
  route("/languages", LanguagesScreen, "languages"),
  route("/users", UsersScreen, "users"),
  route("/admins", AdminAccountsScreen, "adminAccounts"),
  route("/audit", AuditScreen, "audit"),
  route("/recon-breaks", ReconBreaksScreen, "recon"),
  route("/flags", FlagsScreen, "flags"),
  route("/deals", DealManagerScreen, "deals"),
  route("/reco", RecoSettingsScreen, "reco"),
  route("/support", SupportQueueScreen, "support"),
  route("/fraud", FraudReviewScreen, "fraud"),
  route("/ops/brief", OpsBriefScreen, "opsBrief"),
  route("/trust", TrustQueueScreen, "trust"),
  route("/trust/takedowns", TakedownQueueScreen, "takedowns"),
  route("/media/moderation", MediaModerationScreen, "media"),
  route("/user-lookup", UserLookupScreen, "userLookup"),
  route("/chat/escalations", ChatEscalationScreen, "chatEscalations"),
  route("/chat/escalations/$threadId", ChatThreadScreen, "chatJoin"),
  route("/claims/$id", ClaimScreen, "claims"),
  route("/health", HealthScreen, "health"),
  settingsRoute,
  settingsIntegrationsRoute,
  settingsCategoryRoute,
]);

export const router = createRouter({ routeTree, basepath: import.meta.env.BASE_URL });

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}
