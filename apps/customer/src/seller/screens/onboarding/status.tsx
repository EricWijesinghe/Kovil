import { Button, Failed, GlassCard, Loading, Screen, Txt, color } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { ApiError } from "../../../api/client";
import { getMySellerApplication, type SellerApplication } from "../../../api/sellerMoney";
import { PICK_PHOTOS } from "../../../chat/photoPicker";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { applyView, type ApplyView } from "../../../sellerMode/applyView";
import { useAsyncData } from "../../money/useAsyncData";
import { OnboardingWizard, type PickDocument } from "../../wizard/OnboardingWizard";
import { ONBOARDING_STEPS, type OnboardingStep } from "../../wizard/onboarding";

/** 404 means nothing was submitted yet. */
const loadApplication = (token: string): Promise<SellerApplication | null> =>
  getMySellerApplication(token).catch((e: unknown) => {
    if (e instanceof ApiError && e.status === 404) return null;
    throw e;
  });

/** Registration certificates are photographed or picked from the library (JPG); one file per document. */
const pickDocument: PickDocument = async () => (await PICK_PHOTOS(1))[0] ?? null;

/**
 * "Become a seller" (prototype s-apply → s-apply-done / s-apply-rejected → s-approved). Lives under the
 * "status" segment because the seller layout only lets applicants through on such routes.
 */
export default function SellerOnboardingScreen() {
  const { t } = useT();
  const { token, hasRole } = useSession();
  const { step } = useLocalSearchParams<{ step?: string }>();
  const initialStep = ONBOARDING_STEPS.find((s): s is OnboardingStep => s === step);
  const { state, reload } = useAsyncData(loadApplication, token);
  const [wizardStep, setWizardStep] = useState<OnboardingStep | null>(initialStep ?? null);

  const isSeller = hasRole("SELLER");
  const view: ApplyView | null = state.status === "ready" ? applyView(state.data, isSeller) : null;
  const showWizard = wizardStep !== null || view?.kind === "form";

  // The single navigation into seller mode: once the session carries SELLER (now or after the refresh below).
  const approvedSeller = view?.kind === "approved" && isSeller;
  useEffect(() => {
    if (approvedSeller) router.replace("/seller");
  }, [approvedSeller]);

  return (
    <Screen>
      <Txt variant="title" accessibilityRole="header">{t("sellerMode.apply.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? (
        <Failed text={t("sellerMode.apply.loadFailed")} retryLabel={t("sellerMode.apply.retry")} onRetry={reload} />
      ) : null}
      {showWizard ? (
        <OnboardingWizard
          initialStep={wizardStep ?? undefined}
          pickDocument={pickDocument}
          onReview={() => {
            setWizardStep(null);
            reload();
          }}
          onOpenBank={(returnStep) => router.push({ pathname: "/seller/money/payout-account", params: { returnStep } })}
        />
      ) : null}
      {!showWizard && view?.kind === "review" ? <ReviewCard submittedAt={view.submittedAt} onDocuments={() => setWizardStep("documents")} /> : null}
      {!showWizard && view?.kind === "rejected" ? <RejectedCard reason={view.reason} onReapply={() => setWizardStep("business")} /> : null}
      {!showWizard && view?.kind === "approved" ? <Approved needsRoleRefresh={view.needsRoleRefresh} /> : null}
    </Screen>
  );
}

function ReviewCard({ submittedAt, onDocuments }: { readonly submittedAt: string; readonly onDocuments: () => void }) {
  const { t, locale } = useT();
  const parsed = new Date(submittedAt);
  const date = Number.isNaN(parsed.getTime()) ? submittedAt : parsed.toLocaleString(locale === "ko" ? "ko-KR" : "en-US");
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("sellerMode.apply.reviewTitle")}</Txt>
      <Txt dim>{t("sellerMode.apply.reviewBody")}</Txt>
      <Txt variant="caption" dim>{`${t("sellerMode.apply.submittedAt")} · ${date}`}</Txt>
      <Button label={t("sellerMode.apply.documents")} kind="glass" onPress={onDocuments} />
    </GlassCard>
  );
}

function RejectedCard({ reason, onReapply }: { readonly reason: string | null; readonly onReapply: () => void }) {
  const { t } = useT();
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("sellerMode.apply.rejectedTitle")}</Txt>
      <Txt variant="caption" tone={color.danger}>{t("sellerMode.apply.rejectedReason")}</Txt>
      {reason ? <Txt tone={color.danger}>{reason}</Txt> : null}
      <Button label={t("sellerMode.apply.reapply")} onPress={onReapply} />
    </GlassCard>
  );
}

/**
 * Approval adds the SELLER role on the server; the session is re-issued so it reaches this client. The screen
 * navigates once the role is present; a refresh that fails, or still lacks the role, offers a retry.
 */
function Approved({ needsRoleRefresh }: { readonly needsRoleRefresh: boolean }) {
  const { t } = useT();
  const { refresh } = useSession();
  const [failed, setFailed] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    if (!needsRoleRefresh) return;
    let live = true;
    void refresh().then((next) => {
      if (live && !next?.me.roles.includes("SELLER")) setFailed(true);
    });
    return () => {
      live = false;
    };
  }, [needsRoleRefresh, refresh, attempt]);

  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("sellerMode.apply.approvedTitle")}</Txt>
      {failed ? (
        <>
          <Txt tone={color.danger}>{t("sellerMode.apply.refreshFailed")}</Txt>
          <Button
            label={t("sellerMode.apply.retry")}
            onPress={() => {
              setFailed(false);
              setAttempt((n) => n + 1);
            }}
          />
        </>
      ) : (
        <Txt dim>{t("sellerMode.apply.refreshing")}</Txt>
      )}
    </GlassCard>
  );
}
