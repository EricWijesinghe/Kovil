import { Ionicons } from "@expo/vector-icons";
import { Button, Press, Screen, Txt, color, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../src/i18n";
import { safeReturnTo } from "../../src/auth/validate";
import { TERMS_ITEMS, allAgreed, requiredAgreed, toggleAll, toggleItem, type TermsState } from "../../src/auth/termsAgreement";

/** Signup agreements: one "Agree to all" switch over the required and optional items. */
export default function TermsScreen() {
  const { t } = useT();
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  const [agreed, setAgreed] = useState<TermsState>({ terms: false, privacy: false, marketing: false });
  const labels: Record<(typeof TERMS_ITEMS)[number], string> = {
    terms: t("signupFlow.terms.terms"),
    privacy: t("signupFlow.terms.privacy"),
    marketing: t("signupFlow.terms.marketing"),
  };
  return (
    <Screen>
      <Txt variant="headline" accessibilityRole="header">{t("signupFlow.terms.title")}</Txt>
      <Press onPress={() => setAgreed(toggleAll(agreed))} accessibilityRole="checkbox"
        accessibilityState={{ checked: allAgreed(agreed) }} accessibilityLabel={t("signupFlow.terms.all")} style={styles.row}>
        <Ionicons name={allAgreed(agreed) ? "checkmark-circle" : "ellipse-outline"} size={24} color={color.brand.bg} />
        <Txt variant="title">{t("signupFlow.terms.all")}</Txt>
      </Press>
      <View style={styles.list}>
        {TERMS_ITEMS.map((item) => (
          <Press key={item} onPress={() => setAgreed(toggleItem(agreed, item))} accessibilityRole="checkbox"
            accessibilityState={{ checked: agreed[item] }} accessibilityLabel={labels[item]} style={styles.row}>
            <Ionicons name={agreed[item] ? "checkmark-circle" : "ellipse-outline"} size={22} color={color.textDim} />
            <Txt variant="body">{labels[item]}</Txt>
          </Press>
        ))}
      </View>
      <Txt variant="caption" dim>{t("signupFlow.terms.hint")}</Txt>
      <Button label={t("signupFlow.terms.next")} disabled={!requiredAgreed(agreed)}
        onPress={() => router.replace(returnTo ? (safeReturnTo(returnTo) as never) : ("/(shop)/style-quiz/style" as never))} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", gap: space.sm, minHeight: 48 },
  list: { gap: space.sm, marginVertical: space.md },
});
