import { Button, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { listMyCoupons } from "../../../src/api/coupons";
import { useT } from "../../../src/i18n";
import { welcomeCard, type WelcomeCard } from "../../../src/onboarding/welcomeCoupon";
import { useSession } from "../../../src/session/SessionProvider";

/** c-quiz-done: survey complete. The coupon card shows only when this submit issued it, with the wallet's terms and expiry. */
export default function StyleQuizDoneScreen() {
  const { t, locale } = useT();
  const { token } = useSession();
  const { issued } = useLocalSearchParams<{ issued?: string }>();
  const welcome = issued === "1";
  const [card, setCard] = useState<WelcomeCard | undefined>();

  useEffect(() => {
    if (!welcome || !token) return;
    let live = true;
    listMyCoupons(token)
      .then((wallet) => { if (live) setCard(welcomeCard(wallet)); })
      // The card still shows the headline without the wallet; terms and expiry need it.
      .catch(() => undefined);
    return () => { live = false; };
  }, [welcome, token]);

  return (
    <View style={styles.wrap}>
      <Ionicons name="checkmark-circle" size={48} color={color.success} />
      <Txt variant="headline" accessibilityRole="header">{t("onboarding.quiz.doneTitle")}</Txt>
      <Txt variant="body" dim>{welcome ? t("onboarding.quiz.doneSubtitle") : t("onboarding.quiz.doneSaved")}</Txt>
      {welcome ? (
        <>
          <View style={styles.coupon}>
            <Txt variant="caption" tone={color.brand.onBg}>{t("onboarding.quiz.couponKicker")}</Txt>
            <Txt variant="display" tone={color.brand.onBg}>
              {card ? t("quizDone.value", { percent: card.percent }) : t("onboarding.quiz.couponValue")}
            </Txt>
            {card?.capKrw ? <Txt variant="caption" tone={color.brand.onBg}>{t("onboarding.quiz.couponTerms", { cap: formatKrw(card.capKrw) })}</Txt> : null}
            {card && card.minSpendKrw > 0 ? <Txt variant="caption" tone={color.brand.onBg}>{t("quizDone.minSpend", { min: formatKrw(card.minSpendKrw) })}</Txt> : null}
            {card ? (
              <Txt variant="caption" tone={color.brand.onBg}>
                {t("quizDone.expires", { date: new Date(card.endsAt).toLocaleDateString(locale, { month: "short", day: "numeric", year: "numeric" }) })}
              </Txt>
            ) : null}
          </View>
          {card ? <Txt variant="caption" dim style={{ textAlign: "center" }}>{t("quizDone.saved")}</Txt> : null}
        </>
      ) : null}
      <Button label={t("onboarding.quiz.startShopping")} onPress={() => router.replace("/(shop)/(tabs)")} />
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { flex: 1, padding: space.xl, gap: space.md, justifyContent: "center" },
  coupon: {
    padding: space.xl, borderRadius: radius.xl, gap: space.xs, backgroundColor: color.brand.bg,
  },
});
