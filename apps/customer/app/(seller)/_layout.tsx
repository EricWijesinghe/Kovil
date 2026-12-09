import { color } from "@kovil/ui";
import { Redirect, Stack, useSegments } from "expo-router";
import { useRouteDict } from "../../src/i18n";
import { SellerShell } from "../../src/seller/shell/SellerShell";
import { useSession } from "../../src/session/SessionProvider";

/**
 * Server role gate: customers never see seller screens (ADR-012, FR-SEL). Applicants (CUSTOMER with a
 * pending application) may open the onboarding (status) screens and the payout-account bank step only;
 * seller APIs still answer 403 for them.
 */
export default function SellerLayout() {
  const { hasRole } = useSession();
  useRouteDict("seller");
  const segments = useSegments();
  const applicantStatus = segments[segments.length - 1] === "status" || segments.includes("onboarding") || segments.includes("payout-account");
  if (!hasRole("SELLER") && !applicantStatus) return <Redirect href="/(shop)/(tabs)/profile" />;
  return (
    <SellerShell segments={segments}>
      <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.light.bg } }} />
    </SellerShell>
  );
}
