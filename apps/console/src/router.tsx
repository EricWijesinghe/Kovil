import type { ReactElement } from "react";
import { createRootRoute, createRoute, createRouter, redirect } from "@tanstack/react-router";
import { QueryClient } from "@tanstack/react-query";
import { Shell } from "./ui/Shell";
import { sessionQueryOptions, useSessionQuery } from "./auth/useSession";
import { isConsoleRole, type ScreenKey } from "./auth/policy";
import { loadPermissions } from "./auth/usePermissions";
import { SCREEN_PERMISSION, screenAllowed } from "./auth/routeGuard";
import { errorMessage } from "./api/errors";
import { Failed } from "./ui/primitives";
import { LoginPage } from "./auth/LoginPage";
import { Loading } from "./ui/primitives";
import { t } from "./i18n/useT";
import { DashboardScreen } from "./screens/Dashboard";
import { SecurityScreen } from "./screens/Security";
import { ReviewQueueScreen, ReviewDetailScreen } from "./screens/Review";
import { TodayProductsScreen } from "./screens/TodayProducts";
import { SellersScreen } from "./screens/Sellers";
import { SellerDetailScreen } from "./screens/SellerDetail";
import { OrdersScreen } from "./screens/Orders";
import { CouponsPointsScreen, COUPONS_POINTS_TABS, type CouponsPointsTab } from "./screens/CouponsPoints";
import { CommunityScreen } from "./screens/Community";
import { UsersScreen } from "./screens/Users";
import { AdminAccountsScreen } from "./screens/AdminAccounts";
import { AuditScreen } from "./screens/Audit";
import { SettingsCategoryScreen, SettingsScreen } from "./screens/Settings";
import { HealthScreen } from "./screens/Health";
import { PayoutsScreen } from "./screens/Payouts";
import { FinanceScreen } from "./screens/Finance";
import { FeesScreen } from "./screens/Fees";
import { ReviewReportsScreen } from "./screens/ReviewReports";
import { SellerApplicationsScreen } from "./screens/SellerApplications";
import { ReturnsScreen } from "./screens/Returns";
import { DealManagerScreen } from "./deals/DealManagerScreen";
import { RecoSettingsScreen } from "./reco/RecoSettingsScreen";
import { SupportQueueScreen } from "./support/SupportQueueScreen";
import { CmsPagesScreen } from "./screens/cms/CmsPagesScreen";
import { CmsPageEditorScreen } from "./screens/cms/CmsPageEditorScreen";
import { FunnelScreen } from "./screens/analytics/FunnelScreen";
import { LanguagesScreen } from "./screens/analytics/LanguagesScreen";
import { ReconBreaksScreen } from "./screens/ReconBreaks";
import { FlagsScreen } from "./screens/Flags";
import { FraudReviewScreen } from "./screens/FraudReview";
import { OpsBriefScreen } from "./screens/OpsBrief";
import { TrustQueueScreen } from "./trust/TrustQueueScreen";
import { TakedownQueueScreen } from "./trust/TakedownQueueScreen";
import { MediaModerationScreen } from "./media/MediaModerationScreen";
import { UserLookupScreen } from "./userLookup/UserLookupScreen";
import { IntegrationsScreen } from "./settings/integrations/IntegrationsScreen";
import { ChatEscalationScreen } from "./chat/ChatEscalationScreen";
import { ChatThreadScreen } from "./chat/ChatThreadScreen";
import { ClaimScreen } from "./claims/ClaimScreen";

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

const route = <P extends string>(path: P, component: () => ReactElement, key: ScreenKey) =>
  createRoute({ getParentRoute: () => rootRoute, path, component, beforeLoad: screenGuard(key) });

/** Search params carry `?key=` deep links from the health page and the Ctrl+K palette. */
const keySearch = (search: Record<string, unknown>): { key?: string } =>
  typeof search.key === "string" ? { key: search.key } : {};

const settingsRoute = createRoute({ getParentRoute: () => rootRoute, path: "/settings", component: SettingsScreen, validateSearch: keySearch, beforeLoad: screenGuard("settings") });
// Static path, listed before the dynamic `/settings/$group` so it wins.
const settingsIntegrationsRoute = createRoute({ getParentRoute: () => rootRoute, path: "/settings/integrations", component: IntegrationsScreen, beforeLoad: screenGuard("settings") });
const settingsCategoryRoute = createRoute({ getParentRoute: () => rootRoute, path: "/settings/$group", component: SettingsCategoryScreen, validateSearch: keySearch, beforeLoad: screenGuard("settings") });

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
  route("/community", CommunityScreen, "community"),
  route("/review-reports", ReviewReportsScreen, "reviewReports"),
  route("/seller-applications", SellerApplicationsScreen, "sellerApplications"),
  route("/returns", ReturnsScreen, "returns"),
  route("/cms/pages", CmsPagesScreen, "cms"),
  route("/cms/pages/$id", CmsPageEditorScreen, "cms"),
  route("/payouts", PayoutsScreen, "payouts"),
  route("/finance", FinanceScreen, "finance"),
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
