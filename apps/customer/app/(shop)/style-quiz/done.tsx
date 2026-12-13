import { Button, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router, useLocalSearchParams } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../../../src/i18n";

// Mirrors the server-side welcome coupon (V1002): 20% off, capped at ₩20,000.
const WELCOME_CAP_KRW = 20000;

/** Survey complete. The coupon card shows only when this submit issued it. */
export default function StyleQuizDoneScreen() {
  const { t } = useT();
  const { issued } = useLocalSearchParams<{ issued?: string }>();
  const welcome = issued === "1";

  return (
    <View style={styles.wrap}>
      <Ionicons name="checkmark-circle" size={48} color={color.success} />
      <Txt variant="headline" accessibilityRole="header">{t("onboarding.quiz.doneTitle")}</Txt>
      <Txt variant="body" dim>{welcome ? t("onboarding.quiz.doneSubtitle") : t("onboarding.quiz.doneSaved")}</Txt>
      {welcome ? (
        <View style={styles.coupon}>
          <Txt variant="caption" dim>{t("onboarding.quiz.couponKicker")}</Txt>
          <Txt variant="display">{t("onboarding.quiz.couponValue")}</Txt>
          <Txt variant="caption" dim>{t("onboarding.quiz.couponTerms", { cap: formatKrw(WELCOME_CAP_KRW) })}</Txt>
        </View>
      ) : null}
      <Button label={t("onboarding.quiz.startShopping")} onPress={() => router.replace("/(shop)/(tabs)/home")} />
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { flex: 1, padding: space.xl, gap: space.md, justifyContent: "center" },
  coupon: {
    padding: space.xl, borderRadius: radius.xl, gap: space.xs, backgroundColor: color.brand.bg,
  },
});
