import { Press, Txt, color, radius, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../../src/i18n";
import { QuizStep } from "../../../src/quiz/QuizStep";
import { useQuizSkip } from "../../../src/quiz/useQuizSkip";
import { MIN_STYLES, canContinueFromStyles, getStyleQuizDraft, updateStyleQuizDraft } from "../../../src/quiz/styleQuizDraft";

const STYLES = ["minimal", "street", "lovely", "casual", "office", "vintage"] as const;

/** Quiz 1 of 4: pick at least two styles. */
export default function StyleQuizStyleScreen() {
  const skipQuiz = useQuizSkip();
  const { t } = useT();
  const [styles, setStyles] = useState<string[]>(getStyleQuizDraft().styles);
  const toggle = (code: string) =>
    setStyles((prev) => (prev.includes(code) ? prev.filter((c) => c !== code) : [...prev, code]));
  const draft = { ...getStyleQuizDraft(), styles };

  return (
    <QuizStep
      step={1}
      title={t("onboarding.quiz.styleTitle")}
      subtitle={t("onboarding.quiz.styleSubtitle", { min: MIN_STYLES })}
      canNext={canContinueFromStyles(draft)}
      onNext={() => {
        updateStyleQuizDraft({ styles });
        router.push("/(shop)/style-quiz/category");
      }}
      onSkip={skipQuiz}
    >
      <View style={styles2.grid}>
        {STYLES.map((code) => {
          const on = styles.includes(code);
          return (
            <Press key={code} onPress={() => toggle(code)} accessibilityRole="checkbox"
              accessibilityState={{ checked: on }} accessibilityLabel={t(`onboarding.quiz.style.${code}`)} style={styles2.cell}>
              <View style={[styles2.tile, on && styles2.tileOn]}>
                <Txt variant="title">{t(`onboarding.quiz.style.${code}`)}</Txt>
                {on ? <Ionicons name="checkmark-circle" size={22} color={color.brand.bg} /> : null}
              </View>
            </Press>
          );
        })}
      </View>
    </QuizStep>
  );
}

const styles2 = StyleSheet.create({
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  cell: { width: "47%" },
  tile: {
    minHeight: 96, borderRadius: radius.lg, padding: space.md, justifyContent: "space-between",
    backgroundColor: color.glass, borderWidth: 1, borderColor: color.glassBorder,
  },
  tileOn: { borderColor: color.brand.bg, borderWidth: 2 },
});
