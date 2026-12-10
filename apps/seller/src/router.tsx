import { createRootRoute, createRoute, createRouter, Navigate, Outlet } from "@tanstack/react-router";
import { useAuth } from "./auth";
import { useT } from "./i18n";
import { isSeller } from "./session";
import { decideSellerGate } from "./termsRules";
import { useTermsConsent, toConsentState } from "./useTermsConsent";
import { ChatScreen, ClaimApproveScreen, ClaimRejectScreen, ClaimScreen, ReturnConfirmScreen } from "./screens/chat/ChatScreens";
import { LoginScreen } from "./screens/Login";
import { OrdersRoute } from "./screens/OrdersRoute";
import { PlaceholderScreen } from "./screens/Placeholder";
import { TermsScreen } from "./screens/Terms";
import { TermsStatus } from "./screens/TermsParts";
import { TodayScreen } from "./screens/Today";
import { SalesScreen } from "./settlement/SalesScreen";
import { SettleScreen } from "./settlement/SettleScreen";
import { SellerShell } from "./ui/SellerShell";

const rootRoute = createRootRoute({ component: Outlet });

const loginRoute = createRoute({ getParentRoute: () => rootRoute, path: "/login", component: LoginScreen });

const termsRoute = createRoute({ getParentRoute: () => rootRoute, path: "/terms", component: TermsScreen });

/** Every seller screen sits under the shell: no session goes to /login; an unaccepted seller goes to /terms before anything else. */
function ProtectedShell() {
  const { session } = useAuth();
  const { t } = useT();
  const consent = useTermsConsent();
  if (session === null) return <Navigate to="/login" />;
  const gate = decideSellerGate({ access: isSeller(session) ? "seller" : "applicant", consent: toConsentState(consent) });
  if (gate === "terms") return <Navigate to="/terms" />;
  // Applicants have no status page in the seller app (sign-in already refuses non-sellers); send them back to login.
  if (gate === "apply") return <Navigate to="/login" />;
  if (gate === "wait") return <TermsStatus message={t("terms.loading")} />;
  if (gate === "error") {
    return <TermsStatus message={t("terms.loadError")} action={{ label: t("terms.retry"), onClick: () => void consent.refetch() }} />;
  }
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
  termsRoute,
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
