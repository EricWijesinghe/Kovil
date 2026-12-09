import { Button, GlassCard, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { COSMETIC_ATTR, COSMETIC_KEYS } from "./regDraft";
import type { RejectionReason } from "./rejection";

type Translate = ReturnType<typeof useT>["t"];

/** One line per failing rule. Unknown codes fall back to the generic copy. */
function reasonText(reason: RejectionReason, t: Translate): string {
  switch (reason.code) {
    case "LABEL_MISSING": {
      const field = COSMETIC_KEYS.find((k) => COSMETIC_ATTR[k] === reason.detail);
      return t("seller.reg.rejected.labelMissing", { field: field ? t(`seller.reg.cosmetic.field.${field}`) : reason.detail });
    }
    case "PROHIBITED_WORD":
      return t("seller.reg.rejected.prohibited", { word: reason.detail });
    case "MISSING_VARIANT":
      return t("seller.reg.rejected.missingVariant");
    case "MISSING_IMAGE":
      return t("seller.reg.rejected.missingImage");
    default:
      return t("seller.reg.rejected.generic");
  }
}

/** s-reg-done (failed): the automatic check refused the registration. Lists every reason. */
export function RegistrationRejected({ reasons, onFix }: { reasons: RejectionReason[]; onFix: () => void }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <View style={styles.body}>
        <Txt variant="title">{t("seller.reg.rejected.title")}</Txt>
        {reasons.map((reason, i) => (
          <Txt key={`${reason.code}-${i}`} dim>{reasonText(reason, t)}</Txt>
        ))}
        <Button label={t("seller.reg.rejected.fix")} onPress={onFix} />
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  body: { gap: space.md, alignItems: "flex-start" },
});
