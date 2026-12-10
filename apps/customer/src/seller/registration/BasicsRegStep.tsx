import { Field, GlassCard, Txt } from "@kovil/ui";
import { useT } from "../../i18n";
import type { RegStepProps } from "./stepProps";

const digitsOnly = (s: string) => Number(s.replace(/\D/g, "")) || 0;

/** s-reg-1: product name, price and description. */
export function BasicsRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Field label={t("seller.reg.basics.title")} value={draft.title} onChangeText={(v) => set("title", v)} />
      <Txt variant="caption" dim>{t("seller.reg.basics.titleRule")}</Txt>
      <Txt variant="caption" dim>{t("seller.reg.basics.titleExample")}</Txt>
      <Field label={t("seller.reg.basics.price")} value={draft.priceKrw ? String(draft.priceKrw) : ""} keyboardType="number-pad"
        onChangeText={(v) => set("priceKrw", digitsOnly(v))} />
      <Field label={t("seller.reg.basics.description")} value={draft.description} multiline
        onChangeText={(v) => set("description", v)} />
      <Txt variant="caption" dim>{t("seller.reg.basics.translateHint")}</Txt>
    </GlassCard>
  );
}
