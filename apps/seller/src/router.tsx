import { createRootRoute, createRoute, createRouter, Navigate, Outlet } from "@tanstack/react-router";
import { useAuth } from "./auth";
import { useT } from "./i18n";
import { shellAccess } from "./session";
import { decideSellerGate } from "./termsRules";
import { useTermsConsent, toConsentState } from "./useTermsConsent";
import { ChatScreen, ClaimApproveScreen, ClaimRejectScreen, ClaimScreen, ReturnConfirmScreen } from "./screens/chat/ChatScreens";
import { LoginScreen } from "./screens/Login";
import { OrdersRoute } from "./screens/OrdersRoute";
import { ApplyScreen } from "./onboarding/ApplyScreen";
import { ApplyStatusScreen } from "./onboarding/ApplyStatusScreen";
import { NoticesScreen } from "./notices/NoticesScreen";
import { PlaceholderScreen } from "./screens/Placeholder";
import { StaffScreen } from "./store/StaffScreen";
import { StoreScreen } from "./store/StoreScreen";
import { WithdrawScreen } from "./store/WithdrawScreen";
import { TermsScreen } from "./screens/Terms";
import { TermsStatus } from "./screens/TermsParts";
import { TodayScreen } from "./screens/Today";
import { SalesScreen } from "./settlement/SalesScreen";
import { SettleScreen } from "./settlement/SettleScreen";
import { DeletedProductsScreen } from "./screens/products/DeletedProductsScreen";
import { DiscountScreen } from "./screens/products/DiscountScreen";
import { ProductListScreen } from "./screens/products/ProductListScreen";
import { BasicInfoStep } from "./screens/products/registration/BasicInfoStep";
import { OptionsStep } from "./screens/products/registration/OptionsStep";
import { RegistrationRoute } from "./screens/products/registration/RegistrationLayout";
import { ImagesStep } from "./screens/products/registration/ImagesStep";
import { TranslationStep } from "./screens/products/registration/TranslationStep";
import { ResultScreen } from "./screens/products/registration/ResultScreen";
import { ResumeDraft } from "./screens/products/registration/ResumeDraft";
import { ExposureStep } from "./screens/products/registration/ExposureStep";
import { StepThreeScreen } from "./screens/products/registration/StepThreeScreen";
import { SellerShell } from "./ui/SellerShell";

const rootRoute = createRootRoute({ component: Outlet });

const loginRoute = createRoute({ getParentRoute: () => rootRoute, path: "/login", component: LoginScreen });

const termsRoute = createRoute({ getParentRoute: () => rootRoute, path: "/terms", component: TermsScreen });

/**
 * Every seller screen sits under the shell. No session goes to /login; a signed-in applicant without the
 * SELLER role goes to their 입점 status; an approved seller who has not accepted the seller terms goes to
 * /terms (prototype s-approved) before anything else.
 */
function ProtectedShell() {
  const { session } = useAuth();
  const { t } = useT();
  const consent = useTermsConsent();
  const access = shellAccess(session);
  if (access === "login") return <Navigate to="/login" />;
  const gate = decideSellerGate({ access, consent: toConsentState(consent) });
  if (gate === "apply") return <Navigate to="/apply/status" />;
  if (gate === "terms") return <Navigate to="/terms" />;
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
// 입점 (onboarding) sits outside the protected shell: applicants have no seller role yet.
const applyRoute = createRoute({ getParentRoute: () => rootRoute, path: "/apply", component: ApplyScreen });
const applyStatusRoute = createRoute({ getParentRoute: () => rootRoute, path: "/apply/status", component: ApplyStatusScreen });
const storeRoute = createRoute({ getParentRoute: () => shellRoute, path: "/store", component: StoreScreen });

const staffRoute = createRoute({ getParentRoute: () => shellRoute, path: "/staff", component: StaffScreen });

const withdrawRoute = createRoute({ getParentRoute: () => shellRoute, path: "/withdraw", component: WithdrawScreen });

const productsRoute = createRoute({ getParentRoute: () => shellRoute, path: "/products", component: ProductListScreen });

const deletedProductsRoute = createRoute({ getParentRoute: () => shellRoute, path: "/products/deleted", component: DeletedProductsScreen });

const discountRoute = createRoute({ getParentRoute: () => shellRoute, path: "/products/$productId/discount", component: DiscountScreen });
const noticesRoute = createRoute({ getParentRoute: () => shellRoute, path: "/notices", component: NoticesScreen });

/** Product registration (prototype s-reg-*). The pathless layout keeps the in-memory draft across steps. */
const registrationRoute = createRoute({ getParentRoute: () => shellRoute, id: "registration", component: RegistrationRoute });
const regBasicRoute = createRoute({ getParentRoute: () => registrationRoute, path: "/products/new", component: BasicInfoStep });
const regOptionsRoute = createRoute({ getParentRoute: () => registrationRoute, path: "/products/new/2", component: OptionsStep });
const regMeasureRoute = createRoute({ getParentRoute: () => registrationRoute, path: "/products/new/3", component: StepThreeScreen });
const regImagesRoute = createRoute({ getParentRoute: () => registrationRoute, path: "/products/new/4", component: ImagesStep });
const regTranslationRoute = createRoute({ getParentRoute: () => registrationRoute, path: "/products/new/5", component: TranslationStep });
const regExposureRoute = createRoute({ getParentRoute: () => registrationRoute, path: "/products/new/6", component: ExposureStep });
const regResultRoute = createRoute({ getParentRoute: () => registrationRoute, path: "/products/new/done", component: ResultScreen });
const regResumeRoute = createRoute({ getParentRoute: () => registrationRoute, path: "/products/new/resume/$productId", component: ResumeDraft });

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
  termsRoute,
  shellRoute.addChildren([
    todayRoute,
    productsRoute,
    deletedProductsRoute,
    discountRoute,
    ordersRoute,
    noticesRoute,
    salesRoute,
    settleRoute,
    storeRoute,
    staffRoute,
    withdrawRoute,
    placeholderRoute,
    chatRoute,
    chatThreadRoute,
    claimRoute,
    claimRejectRoute,
    claimApproveRoute,
    claimConfirmRoute,
    registrationRoute.addChildren([regBasicRoute, regOptionsRoute, regMeasureRoute, regImagesRoute, regTranslationRoute, regExposureRoute, regResultRoute, regResumeRoute]),
  ]),
]);

export const router = createRouter({ routeTree, defaultPreload: false });

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}
