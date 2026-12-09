import { Field, GlassCard, Txt } from "@kovil/ui";
import { useT } from "../../i18n";
import { BEAUTY_SLUG, type CosmeticsDraft } from "./cosmeticsReg";
import type { RegStepProps } from "./stepProps";

/** s-reg cosmetics: full ingredients, expiry date and manufacturer. Shown for the beauty category only. */
export function CosmeticsRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  if (draft.categorySlug !== BEAUTY_SLUG) return null;
  const c: CosmeticsDraft = draft.cosmetics;
  const patch = (p: Partial<CosmeticsDraft>) => set("cosmetics", { ...c, ...p });
  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.reg.cosmetics.title")}</Txt>
      <Field label={t("seller.reg.cosmetics.ingredients")} value={c.ingredients} multiline onChangeText={(ingredients) => patch({ ingredients })} />
      <Field label={t("seller.reg.cosmetics.expiry")} placeholder="YYYY-MM-DD" autoCapitalize="none" value={c.expiryDate} onChangeText={(expiryDate) => patch({ expiryDate })} />
      <Field label={t("seller.reg.cosmetics.manufacturer")} value={c.manufacturer} onChangeText={(manufacturer) => patch({ manufacturer })} />
    </GlassCard>
  );
}
