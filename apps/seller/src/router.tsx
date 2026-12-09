import { createRootRoute, createRoute, createRouter, Navigate, Outlet } from "@tanstack/react-router";
import { useAuth } from "./auth";
import { LoginScreen } from "./screens/Login";
import { PlaceholderScreen } from "./screens/Placeholder";
import { TodayScreen } from "./screens/Today";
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

const placeholderRoute = createRoute({
  getParentRoute: () => shellRoute,
  path: "/soon/$section",
  component: PlaceholderScreen,
});

const routeTree = rootRoute.addChildren([loginRoute, shellRoute.addChildren([todayRoute, placeholderRoute])]);

export const router = createRouter({ routeTree, defaultPreload: false });

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}
