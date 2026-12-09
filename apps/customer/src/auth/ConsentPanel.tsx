import { Ionicons } from "@expo/vector-icons";
import { Press, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { TermsDoc } from "./TermsDoc";
import { TERMS_ITEMS, allAgreed, toggleAll, toggleItem, type TermsItem, type TermsState } from "./termsAgreement";

/** C-07: "Agree to all", then one row per item (required or optional) with its own View. */
export function ConsentPanel({ value, onChange }: { value: TermsState; onChange: (next: TermsState) => void }) {
  const { t } = useT();
  const [viewing, setViewing] = useState<TermsItem | null>(null);
  const labels: Record<TermsItem, string> = {
    terms: t("signupFlow.terms.terms"),
    privacy: t("signupFlow.terms.privacy"),
    marketing: t("signupFlow.terms.marketing"),
  };
  const checkbox = (checked: boolean) => (
    <Ionicons name={checked ? "checkmark-circle" : "ellipse-outline"} size={22} color={checked ? color.brand.bg : color.textDim} />
  );
  return (
    <View style={styles.list}>
      <Press onPress={() => onChange(toggleAll(value))} accessibilityRole="checkbox"
        accessibilityState={{ checked: allAgreed(value) }} accessibilityLabel={t("signupFlow.terms.all")} style={styles.row}>
        {checkbox(allAgreed(value))}
        <Txt variant="title">{t("signupFlow.terms.all")}</Txt>
      </Press>
      {TERMS_ITEMS.map((item) => (
        <View key={item} style={styles.row}>
          <Press onPress={() => onChange(toggleItem(value, item))} accessibilityRole="checkbox"
            accessibilityState={{ checked: value[item] }} accessibilityLabel={labels[item]} style={styles.grow}>
            {checkbox(value[item])}
            <Txt variant="body">{labels[item]}</Txt>
          </Press>
          <Press onPress={() => setViewing(viewing === item ? null : item)} accessibilityRole="button" accessibilityLabel={`${t("auth.terms.view")}: ${labels[item]}`}>
            <Txt variant="caption" tone={color.brand.text}>{t("auth.terms.view")}</Txt>
          </Press>
        </View>
      ))}
      {viewing ? <TermsDoc title={labels[viewing]} /> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  list: { gap: space.sm },
  row: { flexDirection: "row", alignItems: "center", gap: space.sm, minHeight: 44 },
  grow: { flex: 1, flexDirection: "row", alignItems: "center", gap: space.sm },
});
