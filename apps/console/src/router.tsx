import type { ReactElement } from "react";
import { createRootRoute, createRoute, createRouter } from "@tanstack/react-router";
import { QueryClient } from "@tanstack/react-query";
import { Shell } from "./ui/Shell";
import { useSessionQuery } from "./auth/useSession";
import { isConsoleRole } from "./auth/policy";
import { errorMessage } from "./api/errors";
import { Failed } from "./ui/primitives";
import { LoginPage } from "./auth/LoginPage";
import { Loading } from "./ui/primitives";
import { t } from "./i18n/useT";
import { DashboardScreen } from "./screens/Dashboard";
import { ReviewQueueScreen, ReviewDetailScreen } from "./screens/Review";
import { SellersScreen } from "./screens/Sellers";
import { OrdersScreen } from "./screens/Orders";
import { UsersScreen } from "./screens/Users";
import { AuditScreen } from "./screens/Audit";
import { SettingsCategoryScreen, SettingsScreen } from "./screens/Settings";
import { HealthScreen } from "./screens/Health";
import { PayoutsScreen } from "./screens/Payouts";
import { ReviewReportsScreen } from "./screens/ReviewReports";
import { SellerApplicationsScreen } from "./screens/SellerApplications";
import { ReturnsScreen } from "./screens/Returns";
import { DealManagerScreen } from "./deals/DealManagerScreen";
import { SupportQueueScreen } from "./support/SupportQueueScreen";
import { AdsCampaignsScreen } from "./screens/ads/AdsCampaignsScreen";
import { AdsCampaignDetailScreen } from "./screens/ads/AdsCampaignDetailScreen";
import { CmsPagesScreen } from "./screens/cms/CmsPagesScreen";
import { CmsPageEditorScreen } from "./screens/cms/CmsPageEditorScreen";
import { FunnelScreen } from "./screens/analytics/FunnelScreen";
import { ReconBreaksScreen } from "./screens/ReconBreaks";
import { FlagsScreen } from "./screens/Flags";
import { CouponAdminScreen } from "./promo/CouponAdminScreen";
import { FraudReviewScreen } from "./screens/FraudReview";
import { OpsBriefScreen } from "./screens/OpsBrief";
import { TrustQueueScreen } from "./trust/TrustQueueScreen";
import { TakedownQueueScreen } from "./trust/TakedownQueueScreen";
import { MediaModerationScreen } from "./media/MediaModerationScreen";
import { UserLookupScreen } from "./userLookup/UserLookupScreen";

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
const route = <P extends string>(path: P, component: () => ReactElement) =>
  createRoute({ getParentRoute: () => rootRoute, path, component });

/** Search params carry `?key=` deep links from the health page and the Ctrl+K palette. */
const keySearch = (search: Record<string, unknown>): { key?: string } =>
  typeof search.key === "string" ? { key: search.key } : {};

const settingsRoute = createRoute({ getParentRoute: () => rootRoute, path: "/settings", component: SettingsScreen, validateSearch: keySearch });
const settingsCategoryRoute = createRoute({ getParentRoute: () => rootRoute, path: "/settings/$group", component: SettingsCategoryScreen, validateSearch: keySearch });

const routeTree = rootRoute.addChildren([
  route("/", DashboardScreen),
  route("/review", ReviewQueueScreen),
  route("/review/$id", ReviewDetailScreen),
  route("/sellers", SellersScreen),
  route("/orders", OrdersScreen),
  route("/review-reports", ReviewReportsScreen),
  route("/seller-applications", SellerApplicationsScreen),
  route("/returns", ReturnsScreen),
  route("/ads/campaigns", AdsCampaignsScreen),
  route("/ads/campaigns/$id", AdsCampaignDetailScreen),
  route("/cms/pages", CmsPagesScreen),
  route("/cms/pages/$id", CmsPageEditorScreen),
  route("/payouts", PayoutsScreen),
  route("/funnel", FunnelScreen),
  route("/promo/coupons", CouponAdminScreen),
  route("/users", UsersScreen),
  route("/audit", AuditScreen),
  route("/recon-breaks", ReconBreaksScreen),
  route("/flags", FlagsScreen),
  route("/deals", DealManagerScreen),
  route("/support", SupportQueueScreen),
  route("/fraud", FraudReviewScreen),
  route("/ops/brief", OpsBriefScreen),
  route("/trust", TrustQueueScreen),
  route("/trust/takedowns", TakedownQueueScreen),
  route("/media/moderation", MediaModerationScreen),
  route("/user-lookup", UserLookupScreen),
  route("/health", HealthScreen),
  settingsRoute,
  settingsCategoryRoute,
]);

export const queryClient = new QueryClient({ defaultOptions: { queries: { staleTime: 15_000, retry: 1 } } });

export const router = createRouter({ routeTree, basepath: import.meta.env.BASE_URL });

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}
