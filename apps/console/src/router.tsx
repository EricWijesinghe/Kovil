import type { ReactElement } from "react";
import { createRootRoute, createRoute, createRouter } from "@tanstack/react-router";
import { QueryClient } from "@tanstack/react-query";
import { Shell } from "./ui/Shell";
import { useSession } from "./auth/useSession";
import { LoginPage } from "./auth/LoginPage";
import { Loading } from "./ui/primitives";
import { t } from "./i18n/useT";
import { DashboardScreen } from "./screens/Dashboard";
import { ReviewQueueScreen, ReviewDetailScreen } from "./screens/Review";
import { SellersScreen } from "./screens/Sellers";
import { OrdersScreen } from "./screens/Orders";
import { CampaignsScreen, CampaignEditorScreen } from "./screens/Campaigns";
import { UsersScreen } from "./screens/Users";
import { AuditScreen } from "./screens/Audit";
import { SettingsScreen } from "./screens/Settings";
import { PayoutsScreen } from "./screens/Payouts";

function Root() {
  const me = useSession();
  if (me === undefined) return <Loading label={t("c.loading")} />;
  if (me === null) return <LoginPage />;
  return <Shell me={me} />;
}

const rootRoute = createRootRoute({ component: Root });
const route = <P extends string>(path: P, component: () => ReactElement) =>
  createRoute({ getParentRoute: () => rootRoute, path, component });

const routeTree = rootRoute.addChildren([
  route("/", DashboardScreen),
  route("/review", ReviewQueueScreen),
  route("/review/$id", ReviewDetailScreen),
  route("/sellers", SellersScreen),
  route("/orders", OrdersScreen),
  route("/campaigns", CampaignsScreen),
  route("/campaigns/$id", CampaignEditorScreen),
  route("/payouts", PayoutsScreen),
  route("/users", UsersScreen),
  route("/audit", AuditScreen),
  route("/settings", SettingsScreen),
]);

export const queryClient = new QueryClient({ defaultOptions: { queries: { staleTime: 15_000, retry: 1 } } });

export const router = createRouter({ routeTree });

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}
