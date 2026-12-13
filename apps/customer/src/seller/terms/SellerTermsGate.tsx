import { Failed, Loading } from "@kovil/ui";
import type { ReactNode } from "react";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { useAsyncData } from "../money/useAsyncData";
import { getTermsConsent } from "./termsApi";
import { decideSellerGate, type ConsentState } from "./termsModel";
import { TermsConsentScreen } from "./TermsConsentScreen";

/**
 * Sellers accept the current seller terms before any other seller screen (S-03). Applicants pass straight
 * through to the application screens. Fails closed: a consent that cannot be loaded blocks seller mode.
 */
export function SellerTermsGate({ skip, children }: { readonly skip: boolean; readonly children: ReactNode }) {
  const { t } = useT();
  const { token, hasRole } = useSession();
  const isSeller = hasRole("SELLER") && !skip;
  const { state, reload } = useAsyncData(isSeller ? getTermsConsent : null, token);
  const consent: ConsentState = state.status === "ready" ? { status: "ready", consent: state.data } : state;
  switch (decideSellerGate(isSeller, consent)) {
    case "apply":
    case "open":
      return <>{children}</>;
    case "wait":
      return <Loading />;
    case "error":
      return <Failed text={t("sellerMode.terms.loadFailed")} retryLabel={t("sellerMode.terms.retry")} onRetry={reload} />;
    case "terms":
      return state.status === "ready" ? <TermsConsentScreen termsVersion={state.data.termsVersion} onAccepted={reload} /> : null;
  }
}
