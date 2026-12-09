import { Field, GlassCard, Txt } from "@kovil/ui";
import { useT } from "../../i18n";
import type { RegStepProps } from "./stepProps";

/** openapi SellerProductDraft.modelInfo maxLength. */
const MODEL_INFO_MAX = 500;
const digitsOnly = (s: string) => Number(s.replace(/\D/g, "")) || 0;

/** s-reg-1: product name, price and description. */
export function BasicsRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Field label={t("seller.reg.basics.title")} value={draft.title} onChangeText={(v) => set("title", v)} />
      <Field label={t("seller.reg.basics.price")} value={draft.priceKrw ? String(draft.priceKrw) : ""} keyboardType="number-pad"
        onChangeText={(v) => set("priceKrw", digitsOnly(v))} />
      <Field label={t("seller.reg.basics.description")} value={draft.description} multiline
        onChangeText={(v) => set("description", v)} />
      <Field label={t("seller.wizard.modelInfo")} value={draft.modelInfo} maxLength={MODEL_INFO_MAX}
        onChangeText={(v) => set("modelInfo", v)} />
      <Txt variant="caption" dim>{t("seller.reg.basics.translateHint")}</Txt>
    </GlassCard>
  );
}
