import { Button, GlassCard, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { COSMETIC_ATTR, COSMETIC_KEYS } from "./regDraft";

/** s-reg-done (failed): the automatic check refused the registration. Reason is the violation code. */
export function RegistrationRejected({ reason, onFix }: { reason: string; onFix: () => void }) {
  const { t } = useT();
  const [code, attr] = reason.split(":");
  const field = COSMETIC_KEYS.find((k) => COSMETIC_ATTR[k] === attr);
  const text =
    code === "LABEL_MISSING"
      ? t("seller.reg.rejected.labelMissing", { field: field ? t(`seller.reg.cosmetic.field.${field}`) : (attr ?? "") })
      : code === "PROHIBITED_WORD"
        ? t("seller.reg.rejected.prohibited")
        : t("seller.reg.rejected.generic");
  return (
    <GlassCard strong>
      <View style={styles.body}>
        <Txt variant="title">{t("seller.reg.rejected.title")}</Txt>
        <Txt dim>{text}</Txt>
        <Button label={t("seller.reg.rejected.fix")} onPress={onFix} />
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  body: { gap: space.md, alignItems: "flex-start" },
});
