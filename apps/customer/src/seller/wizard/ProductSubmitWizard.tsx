import { Button, GlassCard, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { listCategories } from "../../api/catalog";
import { newIdempotencyKey } from "../../api/commerce";
import type { Category } from "../../api/types";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { BasicsStep, PhotosStep, ShippingStep } from "./ProductStepFields";
import { ListingAssistPanel, type ListingDraftRequest, type LocalizedText } from "./ListingAssistPanel";
import { SizeChartStep, VariantsStep } from "./VariantStepFields";
import {
  emptyProductDraft, nextProductStep, PRODUCT_STEPS, prevProductStep, toProductDraft, validateStep,
  type ProductStep, type ProductWizardDraft,
} from "./productDraft";
import { createSellerDraft, submitSellerProduct, type SellerProductRef } from "./sellerApi";
import type { DraftSetter } from "./ProductStepFields";
import { TranslationStepFields } from "./TranslationStepFields";

/**
 * Six-step product submit: photos, basics, variants, size chart, shipping, preview.
 * Create (DRAFT) and submit (PENDING_REVIEW) are separate calls. A failed submit keeps the draft id,
 * so retry only repeats the submit and never creates a second product.
 */
export function ProductSubmitWizard() {
  const { t, locale } = useT();
  const { token } = useSession();
  const [categories, setCategories] = useState<Category[]>([]);
  const [draft, setDraft] = useState<ProductWizardDraft>(emptyProductDraft);
  const [step, setStep] = useState<ProductStep>("photos");
  const [errors, setErrors] = useState<string[]>([]);
  const [productId, setProductId] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const createKey = useRef(newIdempotencyKey());
  useEffect(() => {
    listCategories(locale).then(setCategories, () => setCategories([]));
  }, [locale]);

  const set: DraftSetter = (k, v) => setDraft((d) => ({ ...d, [k]: v }));

  const goNext = () => {
    const problems = validateStep(step, draft);
    setErrors(problems);
    if (problems.length === 0) setStep(nextProductStep(step));
  };

  const submit = async () => {
    const problems = validateStep("preview", draft);
    setErrors(problems);
    if (problems.length > 0) return;
    setBusy(true);
    setFailed(false);
    try {
      const id = productId ?? (await createSellerDraft(token, toProductDraft(draft), createKey.current)).id;
      setProductId(id);
      await submitSellerProduct(token, id);
      router.replace("/(seller)/products");
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={{ gap: space.lg }}>
      <Txt variant="caption" dim>{t("seller.wizard.stepOf", { step: PRODUCT_STEPS.indexOf(step) + 1, total: PRODUCT_STEPS.length })}</Txt>
      <StepBody step={step} draft={draft} set={set} categories={categories} token={token} />
      {errors.map((e) => <Txt key={e} variant="caption" tone={color.danger}>{t(`seller.product.error.${e}`)}</Txt>)}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.product.error.submitFailed")}</Txt> : null}
      <View style={styles.nav}>
        {step !== "photos" ? <Button label={t("seller.wizard.back")} kind="glass" onPress={() => setStep(prevProductStep(step))} /> : null}
        {step === "preview"
          ? <Button label={t("seller.wizard.submitForReview")} onPress={submit} busy={busy} />
          : <Button label={t("seller.wizard.next")} onPress={goNext} />}
      </View>
    </View>
  );
}

function StepBody({ step, draft, set, categories, token }: { step: ProductStep; draft: ProductWizardDraft; set: DraftSetter; categories: Category[]; token: string | undefined }) {
  switch (step) {
    case "photos": return <PhotosStep draft={draft} set={set} />;
    case "basics": return (
      <View style={{ gap: space.lg }}>
        <ListingAssistPanel token={token} request={assistRequest(draft)} onApply={(_, text) => applyAssist(text, set)} />
        <BasicsStep draft={draft} set={set} categories={categories} />
      </View>
    );
    case "translation": return <TranslationStepFields draft={draft} set={set} token={token} />;
    case "variants": return <VariantsStep draft={draft} set={set} />;
    case "sizeChart": return <SizeChartStep draft={draft} set={set} />;
    case "shipping": return <ShippingStep draft={draft} set={set} />;
    case "preview": return <PreviewCard draft={draft} />;
  }
}

/** Category mapping to catalog ids is not wired yet; the Korean copy is prefilled from the assist draft. */
function assistRequest(draft: ProductWizardDraft): ListingDraftRequest {
  const brand = draft.brand || undefined;
  const color = draft.colors[0];
  const size = draft.sizes[0];
  // exactOptionalPropertyTypes: omit absent optionals instead of passing undefined.
  return {
    productName: draft.titleKo || draft.titleEn,
    ...(brand !== undefined && { brand }),
    ...(color !== undefined && { color }),
    ...(size !== undefined && { size }),
    photoAltTexts: [],
  };
}

/** Only Korean copy is written here; English is previewed and edited on the translation step. */
function applyAssist(text: LocalizedText, set: DraftSetter) {
  if (text.locale === "ko") set("titleKo", text.title);
  set("description", text.description);
}

/** Final read-through before submit. Shows what reviewers will see. */
function PreviewCard({ draft }: { draft: ProductWizardDraft }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Txt variant="bodyLg" style={{ fontWeight: "700" }}>{draft.titleKo || "—"}</Txt>
      {draft.titleEn ? <Txt variant="caption" dim>{draft.titleEn}</Txt> : null}
      <Txt variant="caption" dim>{draft.brand} · {draft.priceKrw} KRW · {t(`shop.fit.${draft.fit}`)}</Txt>
      <Txt variant="caption" dim>{t("seller.wizard.photoCount", { count: draft.photos.length })}</Txt>
      <Txt variant="caption" dim>{t("seller.wizard.variantCount", { count: draft.sizes.length * draft.colors.length })}</Txt>
      <Txt variant="caption" dim>{t("seller.wizard.sizeChartCount", { count: draft.sizeChart.length })}</Txt>
    </GlassCard>
  );
}

/** Shown on a product rejected in review: the reviewer's note and a resubmit action. */
export function RejectionNotice({ product, onResubmit, busy }: { product: SellerProductRef; onResubmit: () => void; busy: boolean }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Txt tone={color.danger}>{t(product.status === "TAKEN_DOWN" ? "seller.product.takenDown" : "seller.product.rejected")}</Txt>
      <Txt variant="caption" dim>{product.reviewNote ?? t("seller.product.noReason")}</Txt>
      <Button label={t("seller.product.resubmit")} onPress={onResubmit} busy={busy} />
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  nav: { flexDirection: "row", gap: space.sm, justifyContent: "space-between" },
});
