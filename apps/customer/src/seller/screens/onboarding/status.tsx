import { Screen, Txt } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useT } from "../../../i18n";
import { OnboardingWizard } from "../../wizard/OnboardingWizard";
import { ONBOARDING_STEPS, type OnboardingStep } from "../../wizard/onboarding";

/**
 * Seller onboarding wizard. Lives under the "status" segment because the seller layout only lets
 * applicants through on a route whose last segment is "status".
 */
export default function SellerOnboardingScreen() {
  const { t } = useT();
  const { step } = useLocalSearchParams<{ step?: string }>();
  const initialStep = ONBOARDING_STEPS.find((s): s is OnboardingStep => s === step);
  return (
    <Screen>
      <Txt variant="title">{t("seller.onboarding.title")}</Txt>
      <OnboardingWizard
        initialStep={initialStep}
        onReview={() => router.push("/(seller)/money/status")}
        onOpenBank={(returnStep) => router.push({ pathname: "/(seller)/money/payout-account", params: { returnStep } })}
      />
    </Screen>
  );
}
