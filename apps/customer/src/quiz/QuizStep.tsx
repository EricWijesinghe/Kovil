import { Ionicons } from "@expo/vector-icons";
import { Button, Press, Screen, Txt, color, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";

export const QUIZ_STEPS = 4;

/** One style-quiz screen (prototype c-quiz-n): back · "n / 4" · Skip, pink progress bar, title, picks, Next. */
export function QuizStep({ step, title, subtitle, children, nextLabel, canNext = true, busy, onNext, onSkip }: {
  step: number; title: string; subtitle: string; children: ReactNode; nextLabel?: string;
  canNext?: boolean; busy?: boolean; onNext: () => void; onSkip: () => void;
}) {
  const { t } = useT();
  return (
    <Screen>
      <View style={styles.bar}>
        <Press onPress={() => router.back()} accessibilityLabel={t("onboarding.quiz.back")} style={styles.side}>
          <Ionicons name="chevron-back" size={24} color={color.text} />
        </Press>
        <Txt variant="bodyLg" style={styles.count}>{`${step} / ${QUIZ_STEPS}`}</Txt>
        <Press onPress={onSkip} style={[styles.side, styles.end]} accessibilityRole="button" accessibilityLabel={t("onboarding.quiz.skip")}>
          <Txt variant="caption" dim>{t("onboarding.quiz.skip")}</Txt>
        </Press>
      </View>
      <View
        style={styles.track}
        accessibilityRole="progressbar"
        accessibilityValue={{ min: 0, max: QUIZ_STEPS, now: step }}
        accessibilityLabel={t("onboarding.quiz.progress", { step, total: QUIZ_STEPS })}
      >
        <View style={[styles.fill, { width: `${(step / QUIZ_STEPS) * 100}%` }]} />
      </View>
      <Txt variant="headline" accessibilityRole="header">{title}</Txt>
      <Txt variant="body" dim>{subtitle}</Txt>
      <View style={styles.body}>{children}</View>
      <Button label={nextLabel ?? t("onboarding.quiz.next")} onPress={onNext} disabled={!canNext} busy={busy ?? false} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  bar: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", marginBottom: space.md, minHeight: 44 },
  side: { minWidth: 44, minHeight: 44, justifyContent: "center" },
  end: { alignItems: "flex-end" },
  count: { fontSize: 17, fontWeight: "700" },
  track: { height: 4, borderRadius: radius.pill, backgroundColor: color.line, overflow: "hidden", marginBottom: space.sm },
  fill: { height: 4, borderRadius: radius.pill, backgroundColor: color.brand.bg },
  body: { gap: space.md, marginVertical: space.lg },
});
