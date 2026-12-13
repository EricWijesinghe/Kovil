import { color } from "@kovil/ui";
import { Redirect, Stack, useSegments } from "expo-router";
import { loadTermsAgreed } from "../../src/seller/terms/useApplicantState";
import { mustAgreeTerms } from "../../src/seller/terms/logic";
import { useAsyncData } from "../../src/seller/money/useAsyncData";
import { SellerShell } from "../../src/seller/shell/SellerShell";
import { useSession } from "../../src/session/SessionProvider";

/**
 * Server role gate: customers never see seller screens (ADR-012, FR-SEL). Applicants (CUSTOMER with a
 * pending application) may open the onboarding (status), terms, invitation and payout-account bank
 * screens only; seller APIs still answer 403 for them. An approved seller who has not agreed to the
 * current seller terms is held on the terms screen until they agree.
 */
export default function SellerLayout() {
  const { hasRole, token } = useSession();
  const segments = useSegments();
  const isSeller = hasRole("SELLER");
  const termsState = useAsyncData(loadTermsAgreed, isSeller ? token : undefined);
  const applicantStatus =
    segments[segments.length - 1] === "status" ||
    segments.includes("onboarding") ||
    segments.includes("payout-account") ||
    segments.includes("terms") ||
    segments.includes("invitations");
  if (!isSeller && !applicantStatus) return <Redirect href="/(shop)/(tabs)/profile" />;
  const agreed = termsState.state.status === "ready" ? termsState.state.data : null;
  if (isSeller && mustAgreeTerms(agreed) && !segments.includes("terms")) return <Redirect href="/(seller)/terms" />;
  return (
    <SellerShell segments={segments}>
      <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.light.bg } }} />
    </SellerShell>
  );
}
