import { Field, GlassCard, Txt } from "@kovil/ui";
import { useT } from "../../i18n";
import type { RegStepProps } from "./stepProps";

/** s-reg-5: the Korean name, the English name (seller override wins over machine translation). */
export function TranslationRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.reg.translation.title")}</Txt>
      <Txt variant="caption" dim>{t("seller.reg.translation.koName")}</Txt>
      <Txt variant="bodyLg">{draft.title.trim() || "–"}</Txt>
      <Field label={t("seller.reg.translation.enLabel")} value={draft.titleEn} onChangeText={(v) => set("titleEn", v)} />
      <Txt variant="caption" dim>{t("seller.reg.translation.hint")}</Txt>
      <Txt variant="caption" dim>{t("seller.reg.translation.description")}</Txt>
      <Txt variant="caption">{draft.description.trim() || "–"}</Txt>
    </GlassCard>
  );
}
