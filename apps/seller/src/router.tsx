import { createRootRoute, createRoute, createRouter, Navigate, Outlet } from "@tanstack/react-router";
import { useAuth } from "./auth";
import { ChatScreen, ClaimApproveScreen, ClaimRejectScreen, ClaimScreen, ReturnConfirmScreen } from "./screens/chat/ChatScreens";
import { LoginScreen } from "./screens/Login";
import { OrdersRoute } from "./screens/OrdersRoute";
import { ApplyScreen } from "./onboarding/ApplyScreen";
import { ApplyStatusScreen } from "./onboarding/ApplyStatusScreen";
import { PlaceholderScreen } from "./screens/Placeholder";
import { TodayScreen } from "./screens/Today";
import { SalesScreen } from "./settlement/SalesScreen";
import { SettleScreen } from "./settlement/SettleScreen";
import { SellerShell } from "./ui/SellerShell";

const rootRoute = createRootRoute({ component: Outlet });

const loginRoute = createRoute({ getParentRoute: () => rootRoute, path: "/login", component: LoginScreen });

/** Every seller screen sits under the shell, which redirects anyone without a seller session to /login. */
function ProtectedShell() {
  const { session } = useAuth();
  if (session === null) return <Navigate to="/login" />;
  return (
    <SellerShell>
      <Outlet />
    </SellerShell>
  );
}

const shellRoute = createRoute({ getParentRoute: () => rootRoute, id: "shell", component: ProtectedShell });

const todayRoute = createRoute({ getParentRoute: () => shellRoute, path: "/", component: TodayScreen });

const salesRoute = createRoute({ getParentRoute: () => shellRoute, path: "/sales", component: SalesScreen });

const settleRoute = createRoute({ getParentRoute: () => shellRoute, path: "/settle", component: SettleScreen });

const placeholderRoute = createRoute({
  getParentRoute: () => shellRoute,
  path: "/soon/$section",
  component: PlaceholderScreen,
});

const ordersRoute = createRoute({ getParentRoute: () => shellRoute, path: "/orders/$tab", component: OrdersRoute });
// 입점 (onboarding) sits outside the protected shell: applicants have no seller role yet.
const applyRoute = createRoute({ getParentRoute: () => rootRoute, path: "/apply", component: ApplyScreen });
const applyStatusRoute = createRoute({ getParentRoute: () => rootRoute, path: "/apply/status", component: ApplyStatusScreen });

/** Chat and claims share one workspace; the claim steps are sub-paths of the thread (prototype s-claim*, s-return-confirm). */
const chatRoute = createRoute({ getParentRoute: () => shellRoute, path: "/chat", component: ChatScreen });
const chatThreadRoute = createRoute({ getParentRoute: () => shellRoute, path: "/chat/$threadId", component: ChatScreen });
const claimRoute = createRoute({ getParentRoute: () => shellRoute, path: "/chat/$threadId/claim", component: ClaimScreen });
const claimRejectRoute = createRoute({
  getParentRoute: () => shellRoute,
  path: "/chat/$threadId/claim/reject",
  component: ClaimRejectScreen,
});
const claimApproveRoute = createRoute({
  getParentRoute: () => shellRoute,
  path: "/chat/$threadId/claim/approve",
  component: ClaimApproveScreen,
});
const claimConfirmRoute = createRoute({
  getParentRoute: () => shellRoute,
  path: "/chat/$threadId/claim/confirm",
  component: ReturnConfirmScreen,
});

const routeTree = rootRoute.addChildren([
  loginRoute,
  applyRoute,
  applyStatusRoute,
  shellRoute.addChildren([
    todayRoute,
    ordersRoute,
    salesRoute,
    settleRoute,
    placeholderRoute,
    chatRoute,
    chatThreadRoute,
    claimRoute,
    claimRejectRoute,
    claimApproveRoute,
    claimConfirmRoute,
  ]),
]);

export const router = createRouter({ routeTree, defaultPreload: false });

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}
