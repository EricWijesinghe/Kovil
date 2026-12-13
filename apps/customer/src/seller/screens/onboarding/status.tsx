import { Loading, Screen, Txt } from "@kovil/ui";
import { Redirect, router, useLocalSearchParams } from "expo-router";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";
import { applicantDestination } from "../../terms/logic";
import { loadApplicantState } from "../../terms/useApplicantState";
import { OnboardingWizard } from "../../wizard/OnboardingWizard";
import { ONBOARDING_STEPS, type OnboardingStep } from "../../wizard/onboarding";

/**
 * Seller onboarding wizard. Lives under the "status" segment because the seller layout only lets
 * applicants through on a route whose last segment is "status". A rejected applicant lands on the
 * reason screen unless they chose to reapply; an approved seller must agree to the terms first.
 */
export default function SellerOnboardingScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { step, reapply } = useLocalSearchParams<{ step?: string; reapply?: string }>();
  const { state } = useAsyncData(loadApplicantState, token);
  const initialStep = ONBOARDING_STEPS.find((s): s is OnboardingStep => s === step);
  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "ready") {
    const destination = applicantDestination(state.data.application?.status ?? null, state.data.termsAgreed);
    if (destination === "terms") return <Redirect href="/(seller)/terms" />;
    if (destination === "rejected" && !reapply) return <Redirect href="/(seller)/onboarding/rejected" />;
  }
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
