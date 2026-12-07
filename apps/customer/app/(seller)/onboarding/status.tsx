import { Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useT } from "../../../src/i18n";
import { OnboardingWizard } from "../../../src/seller/wizard/OnboardingWizard";

/**
 * Seller onboarding wizard. Lives under the "status" segment because the seller layout only lets
 * applicants through on a route whose last segment is "status" (see docs/wiring/seller-wizards.md).
 */
export default function SellerOnboardingScreen() {
  const { t } = useT();
  return (
    <Screen>
      <Txt variant="title">{t("seller.onboarding.title")}</Txt>
      <OnboardingWizard onReview={() => router.push("/(seller)/money/status")} />
    </Screen>
  );
}
