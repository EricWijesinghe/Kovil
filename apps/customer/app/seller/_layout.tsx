import { color } from "@kovil/ui";
import { Redirect, Stack, useSegments } from "expo-router";
import { View } from "react-native";
import { SellerModeBar } from "../../src/seller/mode/SellerModeBar";
import { SellerModeScope } from "../../src/seller/mode/SellerModeScope";
import { SellerShell } from "../../src/seller/shell/SellerShell";
import { SellerTermsGate } from "../../src/seller/terms/SellerTermsGate";
import { useSession } from "../../src/session/SessionProvider";

/**
 * Seller mode (/seller). Server role gate: customers never see seller screens (ADR-012, FR-SEL). Applicants
 * (CUSTOMER with a pending application) may open the onboarding (status) screens and the payout-account bank
 * step only; seller APIs still answer 403 for them. Sellers accept the seller terms first, and seller mode has
 * its own language (Korean by default) without changing the customer app's.
 */
export default function SellerLayout() {
  const { hasRole } = useSession();
  const segments = useSegments();
  const applicantStatus = segments[segments.length - 1] === "status" || segments.includes("onboarding") || segments.includes("payout-account");
  if (!hasRole("SELLER") && !applicantStatus) return <Redirect href="/(shop)/(tabs)/profile" />;
  return (
    <SellerModeScope>
      <View style={{ flex: 1, backgroundColor: color.light.bg }}>
        <SellerModeBar />
        <SellerTermsGate>
          <SellerShell segments={segments}>
            <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.light.bg } }} />
          </SellerShell>
        </SellerTermsGate>
      </View>
    </SellerModeScope>
  );
}
