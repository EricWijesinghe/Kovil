import { Ionicons } from "@expo/vector-icons";
import { color, Press, Txt, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { TermsDoc, type TermsDocItem } from "./TermsDoc";
import { TERMS_ITEMS, allAgreed, toggleAll, toggleItem, type TermsItem, type TermsState } from "./termsAgreement";

/** Items that have a document to View (age 14+ is enforced by the birth-date field instead). */
const DOC_ITEMS: readonly TermsDocItem[] = ["terms", "privacy", "marketing"];

/** C-07: one "agree to all" switch, three required items and one optional, each with a View link. */
export function TermsChecklist({ value, onChange }: { value: TermsState; onChange: (next: TermsState) => void }) {
  const { t } = useT();
  const [viewing, setViewing] = useState<TermsDocItem | null>(null);
  const check = (on: boolean) => (on ? "checkmark-circle" : "ellipse-outline");
  return (
    <View style={styles.list}>
      <Press onPress={() => onChange(toggleAll(value))} accessibilityRole="checkbox"
        accessibilityState={{ checked: allAgreed(value) }} accessibilityLabel={t("auth.terms.all")} style={styles.row}>
        <Ionicons name={check(allAgreed(value))} size={24} color={color.brand.bg} />
        <Txt variant="title">{t("auth.terms.all")}</Txt>
      </Press>
      {TERMS_ITEMS.map((item: TermsItem) => (
        <View key={item} style={styles.row}>
          <Press onPress={() => onChange(toggleItem(value, item))} accessibilityRole="checkbox"
            accessibilityState={{ checked: value[item] }} accessibilityLabel={t(`auth.terms.item.${item}`)} style={styles.grow}>
            <Ionicons name={check(value[item])} size={22} color={color.textDim} />
            <Txt variant="body">{t(`auth.terms.item.${item}`)}</Txt>
          </Press>
          {isDocItem(item) ? (
            <Press onPress={() => setViewing(viewing === item ? null : item)} accessibilityRole="button">
              <Txt variant="caption" tone={color.brand.text}>{t("auth.terms.view")}</Txt>
            </Press>
          ) : null}
        </View>
      ))}
      {viewing ? <TermsDoc item={viewing} /> : null}
    </View>
  );
}

function isDocItem(item: TermsItem): item is TermsDocItem {
  return (DOC_ITEMS as readonly TermsItem[]).includes(item);
}

const styles = StyleSheet.create({
  list: { gap: space.sm },
  row: { flexDirection: "row", alignItems: "center", gap: space.sm, minHeight: 44 },
  grow: { flex: 1, flexDirection: "row", alignItems: "center", gap: space.sm },
});
