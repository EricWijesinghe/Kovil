import { Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import type { ProductWizardDraft } from "./productDraft";
import type { DraftSetter } from "./ProductStepFields";
import { previewSellerProductTranslation, type TranslationPreview } from "./sellerApi";

interface StepProps { draft: ProductWizardDraft; set: DraftSetter; token: string | undefined }

/**
 * s-reg-5: the English copy buyers see, translated from the Korean text. The seller's own English
 * name overrides the provider text. Nothing is stored until the product is saved.
 */
export function TranslationStepFields({ draft, set, token }: StepProps) {
  const { t } = useT();
  const [preview, setPreview] = useState<TranslationPreview | null>(null);
  const [failed, setFailed] = useState(false);
  const title = draft.titleKo.trim();

  useEffect(() => {
    if (!title) return;
    let live = true;
    setFailed(false);
    previewSellerProductTranslation(token, { title, description: draft.description.trim() }).then(
      (p) => { if (live) setPreview(p); },
      () => { if (live) setFailed(true); },
    );
    return () => { live = false; };
  }, [token, title, draft.description]);

  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.wizard.translationHint")}</Txt>
      <Txt variant="caption" dim>{t("seller.wizard.autoEnglishName")}</Txt>
      <Txt variant="bodyLg">{failed ? t("seller.product.error.previewFailed") : preview?.titleEn ?? t("seller.wizard.translating")}</Txt>
      <Field label={t("seller.wizard.englishNameEdit")} value={draft.titleEn} onChangeText={(v) => set("titleEn", v)} />
      <View style={styles.body}>
        <Txt variant="caption" dim>{t("seller.wizard.descriptionEnglish")}</Txt>
        <Txt variant="caption">{preview?.descriptionEn ?? ""}</Txt>
        {preview && !preview.translated ? <Txt variant="caption" tone={color.danger}>{t("seller.wizard.translationUnavailable")}</Txt> : null}
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  body: { gap: space.xs },
});
