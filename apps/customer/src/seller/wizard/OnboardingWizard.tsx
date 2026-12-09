import { Button, Chip, Failed, Field, GlassCard, Loading, Txt, color, space } from "@kovil/ui";
import { useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { ApiError } from "../../api/client";
import { newIdempotencyKey } from "../../api/commerce";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { getMySellerApplication } from "../../api/sellerMoney";
import { useAsyncData } from "../money/useAsyncData";
import { applyForSeller } from "./sellerApi";
import { clearSellerDraft, readSellerDraft, saveSellerDraft } from "./draftStore";
import { uploadSellerDocument, type PickedDocument, type SellerDocType } from "./sellerDocuments";
import {
  emptyOnboarding, INTEGRATION_SOLUTIONS, nextOnboardingStep, ONBOARDING_STEPS, prevOnboardingStep, toApplicationBody,
  validateOnboarding, type BusinessType, type IntegrationSolution, type OnboardingDraft, type OnboardingStep,
} from "./onboarding";

/** Application documents (prototype s-apply): business registration, mail-order report, bank account copy. */
const DOCUMENTS: readonly SellerDocType[] = ["BUSINESS_REG", "SALES_REG", "BANK_COPY"];

/** Device file picker, supplied by the host screen. Resolves null when the user cancels. */
export type PickDocument = (docType: SellerDocType) => Promise<PickedDocument | null>;
const TYPES: BusinessType[] = ["INDIVIDUAL", "CORP"];

/**
 * Seller application (S-01): business and contact form, bank account, documents, review.
 * Applying is the only write in the business step; a 409 APPLICATION_OPEN means one already exists, so we move on.
 * 임시 저장 keeps the unsent form on this device.
 */
export function OnboardingWizard({ onReview, pickDocument, initialStep, onOpenBank }: {
  onReview: () => void;
  pickDocument?: PickDocument | undefined;
  initialStep?: OnboardingStep | undefined;
  /** Bank step opens the payout-account route (the only importer of PayoutAccountForm, ADR-012 rev 2); returns to nextStep. */
  onOpenBank: (nextStep: OnboardingStep) => void;
}) {
  const { t } = useT();
  const { token } = useSession();
  const [draft, setDraft] = useState<OnboardingDraft>(() => readSellerDraft() ?? emptyOnboarding);
  const [step, setStep] = useState<OnboardingStep>(initialStep ?? "business");
  const [errors, setErrors] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [savedNote, setSavedNote] = useState(false);
  const applyKey = useRef(newIdempotencyKey());
  const set = <K extends keyof OnboardingDraft>(k: K, v: OnboardingDraft[K]) => {
    setSavedNote(false);
    setDraft((d) => ({ ...d, [k]: v }));
  };

  const advance = () => setStep(nextOnboardingStep(step));

  const saveDraft = () => {
    saveSellerDraft(draft);
    setSavedNote(true);
  };

  const applyAndAdvance = async () => {
    const problems = validateOnboarding(draft);
    setErrors(problems);
    if (problems.length > 0) return;
    setBusy(true);
    setFailed(false);
    try {
      await applyForSeller(token, toApplicationBody(draft), applyKey.current);
      clearSellerDraft();
      advance();
    } catch (e) {
      if (e instanceof ApiError && e.code === "APPLICATION_OPEN") advance();
      else setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={{ gap: space.lg }}>
      <Txt variant="caption" dim>{t("seller.onboarding.stepOf", { step: ONBOARDING_STEPS.indexOf(step) + 1, total: ONBOARDING_STEPS.length })}</Txt>
      {step === "business" ? <BusinessStep draft={draft} set={set} /> : null}
      {step === "bank" ? <Button label={t("sellerMoney.openAccount")} kind="glass" onPress={() => onOpenBank(nextOnboardingStep(step))} /> : null}
      {step === "documents" ? <DocumentsStep pickDocument={pickDocument} /> : null}
      {step === "review" ? <ReviewStep onReview={onReview} /> : null}
      {errors.map((e) => <Txt key={e} variant="caption" tone={color.danger}>{t(`seller.onboarding.error.${e}`)}</Txt>)}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.onboarding.error.applyFailed")}</Txt> : null}
      {savedNote ? <Txt variant="caption" dim>{t("seller.onboarding.draftSaved")}</Txt> : null}
      <View style={styles.nav}>
        {step !== "business" && step !== "review" ? (
          <Button label={t("seller.wizard.back")} kind="glass" onPress={() => setStep(prevOnboardingStep(step))} />
        ) : null}
        {step === "business" ? <Button label={t("seller.onboarding.saveDraft")} kind="glass" onPress={saveDraft} /> : null}
        {step === "business" ? <Button label={t("seller.wizard.next")} onPress={applyAndAdvance} busy={busy} /> : null}
        {step === "documents" ? <Button label={t("seller.wizard.next")} onPress={advance} /> : null}
      </View>
    </View>
  );
}

type Setter = <K extends keyof OnboardingDraft>(k: K, v: OnboardingDraft[K]) => void;

function BusinessStep({ draft, set }: { draft: OnboardingDraft; set: Setter }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <View style={styles.row}>
        {TYPES.map((bt) => (
          <Chip key={bt} label={t(`seller.onboarding.type.${bt}`)} selected={draft.businessType === bt} onPress={() => set("businessType", bt)} />
        ))}
      </View>
      <Field label={t("seller.onboarding.displayName")} value={draft.displayName} onChangeText={(v) => set("displayName", v)} />
      <Field label={t("seller.onboarding.regNo")} value={draft.regNo} keyboardType="number-pad" onChangeText={(v) => set("regNo", v)} />
      <Field label={t("seller.onboarding.salesRegNo")} value={draft.salesRegNo} onChangeText={(v) => set("salesRegNo", v)} />
      <Field label={t("seller.onboarding.representative")} value={draft.representative} onChangeText={(v) => set("representative", v)} />
      <Field label={t("seller.onboarding.contactPhone")} value={draft.contactPhone} keyboardType="phone-pad"
        onChangeText={(v) => set("contactPhone", v)} />
      <Field label={t("seller.onboarding.contact")} value={draft.contact} keyboardType="email-address" autoCapitalize="none"
        onChangeText={(v) => set("contact", v)} />
      <Txt variant="caption" dim>{t("seller.onboarding.integration")}</Txt>
      <View style={styles.row}>
        {INTEGRATION_SOLUTIONS.map((s: IntegrationSolution) => (
          <Chip key={s} label={t(`seller.onboarding.solution.${s}`)} selected={draft.integrationSolution === s}
            onPress={() => set("integrationSolution", draft.integrationSolution === s ? "" : s)} />
        ))}
      </View>
      <Txt variant="caption" dim>{t("seller.onboarding.integrationHelp")}</Txt>
      <Field label={t("seller.onboarding.postalCode")} value={draft.postalCode} keyboardType="number-pad" onChangeText={(v) => set("postalCode", v)} />
      <Field label={t("seller.onboarding.road")} value={draft.road} onChangeText={(v) => set("road", v)} />
      <Field label={t("seller.onboarding.detail")} value={draft.detail} onChangeText={(v) => set("detail", v)} />
    </GlassCard>
  );
}

/**
 * Business registration, mail-order report and bank copy are uploaded through the media module.
 * Without a picker the upload buttons are not shown.
 */
function DocumentsStep({ pickDocument }: { pickDocument?: PickDocument | undefined }) {
  const { t } = useT();
  const { token } = useSession();
  const [done, setDone] = useState<Partial<Record<SellerDocType, boolean>>>({});
  const [busyDoc, setBusyDoc] = useState<SellerDocType | null>(null);
  const [failedDoc, setFailedDoc] = useState<SellerDocType | null>(null);

  const upload = async (docType: SellerDocType) => {
    if (!pickDocument) return;
    const file = await pickDocument(docType);
    if (!file) return;
    setBusyDoc(docType);
    setFailedDoc(null);
    try {
      await uploadSellerDocument(token, docType, file);
      setDone((prev) => ({ ...prev, [docType]: true }));
    } catch {
      setFailedDoc(docType);
    } finally {
      setBusyDoc(null);
    }
  };

  return (
    <GlassCard strong>
      {DOCUMENTS.map((docType) => (
        <View key={docType} style={styles.docLine}>
          <Txt style={{ flex: 1 }}>{t(`seller.onboarding.doc.${docType}`)}</Txt>
          {done[docType] ? <Txt variant="caption" dim>{t("seller.onboarding.doc.uploaded")}</Txt> : null}
          {failedDoc === docType ? <Txt variant="caption" tone={color.danger}>{t("seller.onboarding.doc.uploadFailed")}</Txt> : null}
          {pickDocument && !done[docType] ? (
            <Button label={t("seller.onboarding.doc.upload")} kind="glass" busy={busyDoc === docType} onPress={() => upload(docType)} />
          ) : null}
          {!pickDocument && !done[docType] ? <Txt variant="caption" dim>{t("seller.onboarding.doc.uploadPending")}</Txt> : null}
        </View>
      ))}
    </GlassCard>
  );
}

/** Review status from the application record. 404 means nothing submitted yet, shown as NONE. */
function ReviewStep({ onReview }: { onReview: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getMySellerApplication, token);
  if (state.status === "loading") return <Loading />;
  if (state.status === "error") return <Failed text={t("sellerMoney.loadFailed")} retryLabel={t("sellerMoney.retry")} onRetry={reload} />;
  return (
    <GlassCard strong>
      <Txt variant="bodyLg">{t(`seller.onboarding.status.${state.data.status}`)}</Txt>
      <Txt variant="caption" dim>{t("seller.onboarding.reviewTime")}</Txt>
      <Txt variant="caption" dim>{t("seller.onboarding.submittedAt", { date: state.data.submittedAt.slice(0, 10) })}</Txt>
      <Txt variant="caption" dim>{t("seller.onboarding.reference", { id: state.data.id.slice(0, 8) })}</Txt>
      {state.data.reviewNote ? <Txt variant="caption" dim>{state.data.reviewNote}</Txt> : null}
      <Button label={t("seller.onboarding.openStatus")} kind="glass" onPress={onReview} />
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  nav: { flexDirection: "row", gap: space.sm, justifyContent: "space-between", flexWrap: "wrap" },
  docLine: { flexDirection: "row", alignItems: "center", gap: space.sm, paddingVertical: space.xs },
});
