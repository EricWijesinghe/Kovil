import { Button, Chip, Failed, Field, GlassCard, Loading, Txt, color, space } from "@kovil/ui";
import { useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { ApiError } from "../../api/client";
import { newIdempotencyKey } from "../../api/commerce";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { getPayoutAccount } from "../../api/sellerMoney";
import { useAsyncData } from "../money/useAsyncData";
import { applyForSeller } from "./sellerApi";
import { fetchReview } from "./reviewStatus";
import { uploadSellerDocument, type PickedDocument, type SellerDocType } from "./sellerDocuments";
import {
  documentsComplete, emptyOnboarding, nextOnboardingStep, ONBOARDING_STEPS, prevOnboardingStep, toApplicationBody,
  validateOnboarding, type BusinessType, type OnboardingDraft, type OnboardingStep, type RequiredDocType,
} from "./onboarding";

const DOCUMENTS = ["BUSINESS_REG", "SALES_REG", "EKYC_L2"] as const;
const UPLOADABLE: readonly string[] = ["BUSINESS_REG", "SALES_REG"];

/** Device file picker, supplied by the host screen. Resolves null when the user cancels. */
export type PickDocument = (docType: SellerDocType) => Promise<PickedDocument | null>;
const TYPES: BusinessType[] = ["INDIVIDUAL", "CORP"];

/**
 * Seller onboarding: business info, bank account, documents, review.
 * Applying is the only write in the business step; a 409 APPLICATION_OPEN means one already exists, so we move on.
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
  const [draft, setDraft] = useState<OnboardingDraft>(emptyOnboarding);
  const [step, setStep] = useState<OnboardingStep>(initialStep ?? "business");
  const [errors, setErrors] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [docsDone, setDocsDone] = useState<Partial<Record<RequiredDocType, boolean>>>({});
  const applyKey = useRef(newIdempotencyKey());
  const set = <K extends keyof OnboardingDraft>(k: K, v: OnboardingDraft[K]) => setDraft((d) => ({ ...d, [k]: v }));

  const advance = () => setStep(nextOnboardingStep(step));

  /** Bank step only passes once a settlement account is on file (service plan S-01). */
  const bankAndAdvance = async () => {
    if (!token) return;
    setBusy(true);
    setErrors([]);
    try {
      const account = await getPayoutAccount(token);
      if (account) advance();
      else setErrors(["bankRequired"]);
    } catch {
      setErrors(["bankRequired"]);
    } finally {
      setBusy(false);
    }
  };

  const documentsAndAdvance = () => {
    if (!documentsComplete(docsDone)) return setErrors(["documentsRequired"]);
    setErrors([]);
    advance();
  };

  const applyAndAdvance = async () => {
    const problems = validateOnboarding(draft);
    setErrors(problems);
    if (problems.length > 0) return;
    setBusy(true);
    setFailed(false);
    try {
      await applyForSeller(token, toApplicationBody(draft), applyKey.current);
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
      {step === "documents" ? <DocumentsStep pickDocument={pickDocument} done={docsDone} onUploaded={(doc) => setDocsDone((prev) => ({ ...prev, [doc]: true }))} /> : null}
      {step === "review" ? <ReviewStep onReview={onReview} /> : null}
      {errors.map((e) => <Txt key={e} variant="caption" tone={color.danger}>{t(`seller.onboarding.error.${e}`)}</Txt>)}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.onboarding.error.applyFailed")}</Txt> : null}
      <View style={styles.nav}>
        {step !== "business" && step !== "review" ? (
          <Button label={t("seller.wizard.back")} kind="glass" onPress={() => setStep(prevOnboardingStep(step))} />
        ) : null}
        {step === "business" ? <Button label={t("seller.wizard.next")} onPress={applyAndAdvance} busy={busy} /> : null}
        {step === "bank" ? <Button label={t("seller.wizard.next")} onPress={bankAndAdvance} busy={busy} /> : null}
        {step === "documents" ? <Button label={t("seller.wizard.next")} onPress={documentsAndAdvance} /> : null}
      </View>
    </View>
  );
}

function BusinessStep({ draft, set }: { draft: OnboardingDraft; set: <K extends keyof OnboardingDraft>(k: K, v: OnboardingDraft[K]) => void }) {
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
      <Field label={t("seller.onboarding.contact")} value={draft.contact} keyboardType="email-address" autoCapitalize="none"
        onChangeText={(v) => set("contact", v)} />
      <Field label={t("seller.onboarding.contactPhone")} value={draft.contactPhone} keyboardType="phone-pad"
        onChangeText={(v) => set("contactPhone", v)} />
      <Field label={t("seller.onboarding.integrationSolution")} value={draft.integrationSolution}
        onChangeText={(v) => set("integrationSolution", v)} />
      <Field label={t("seller.onboarding.postalCode")} value={draft.postalCode} keyboardType="number-pad" onChangeText={(v) => set("postalCode", v)} />
      <Field label={t("seller.onboarding.road")} value={draft.road} onChangeText={(v) => set("road", v)} />
      <Field label={t("seller.onboarding.detail")} value={draft.detail} onChangeText={(v) => set("detail", v)} />
    </GlassCard>
  );
}

/**
 * Business and sales registration are uploaded through the media module. EKYC_L2 stays pending
 * until its vendor is chosen. Without a picker the upload buttons are not shown.
 */
function DocumentsStep({ pickDocument, done, onUploaded }: {
  pickDocument?: PickDocument | undefined;
  done: Partial<Record<RequiredDocType, boolean>>;
  onUploaded: (doc: RequiredDocType) => void;
}) {
  const { t } = useT();
  const { token } = useSession();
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
      onUploaded(docType);
    } catch {
      setFailedDoc(docType);
    } finally {
      setBusyDoc(null);
    }
  };

  return (
    <GlassCard strong>
      {DOCUMENTS.map((d) => {
        const canUpload = pickDocument !== undefined && UPLOADABLE.includes(d);
        const docType = d as SellerDocType;
        return (
          <View key={d} style={styles.docLine}>
            <Txt style={{ flex: 1 }}>{t(`seller.onboarding.doc.${d}`)}</Txt>
            {done[docType] ? <Txt variant="caption" dim>{t("seller.onboarding.doc.uploaded")}</Txt> : null}
            {failedDoc === docType ? <Txt variant="caption" tone={color.danger}>{t("seller.onboarding.doc.uploadFailed")}</Txt> : null}
            {canUpload && !done[docType] ? (
              <Button label={t("seller.onboarding.doc.upload")} kind="glass" busy={busyDoc === docType} onPress={() => upload(docType)} />
            ) : null}
            {!canUpload && !done[docType] ? <Txt variant="caption" dim>{t("seller.onboarding.doc.uploadPending")}</Txt> : null}
          </View>
        );
      })}
    </GlassCard>
  );
}

/** Review status from the application record. */
function ReviewStep({ onReview }: { onReview: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(fetchReview, token);
  if (state.status === "loading") return <Loading />;
  if (state.status === "error") return <Failed text={t("sellerMoney.loadFailed")} retryLabel={t("sellerMoney.retry")} onRetry={reload} />;
  const submitted = state.data.status !== "NONE";
  return (
    <GlassCard strong>
      {submitted ? <Txt variant="title">{t("seller.onboarding.done.title")}</Txt> : null}
      {submitted ? <Txt variant="caption" dim>{t("seller.onboarding.done.notice")}</Txt> : null}
      <Txt variant="bodyLg">{t(`seller.onboarding.status.${state.data.status}`)}</Txt>
      {state.data.reviewNote ? <Txt variant="caption" dim>{state.data.reviewNote}</Txt> : null}
      <Button label={t("seller.onboarding.openStatus")} kind="glass" onPress={onReview} />
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  nav: { flexDirection: "row", gap: space.sm, justifyContent: "space-between" },
  docLine: { flexDirection: "row", alignItems: "center", gap: space.sm, paddingVertical: space.xs },
});
