import { Chip, Txt, color, formatKrw, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { submitStyleSurvey } from "../../../src/api/styleSurvey";
import { QuizStep } from "../../../src/quiz/QuizStep";
import { useQuizSkip } from "../../../src/quiz/useQuizSkip";
import {
  getStyleQuizDraft,
  resetStyleQuizDraft,
  toSurveyAnswers,
  updateStyleQuizDraft,
} from "../../../src/quiz/styleQuizDraft";

// shortcut: preset ranges instead of the prototype's two-thumb slider, add the slider once the design asset lands.
const BUDGETS = [
  { minKrw: 30000, maxKrw: 60000 },
  { minKrw: 60000, maxKrw: 90000 },
  { minKrw: 90000, maxKrw: 150000 },
  { minKrw: 150000, maxKrw: 300000 },
] as const;

/** Quiz 4 of 4: per-item budget. Submitting here saves all four answers and issues the welcome coupon once. */
export default function StyleQuizBudgetScreen() {
  const skipQuiz = useQuizSkip();
  const { t } = useT();
  const { token } = useSession();
  const saved = getStyleQuizDraft().budget;
  const [budget, setBudget] = useState<{ minKrw: number; maxKrw: number } | null>(saved);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const finish = async () => {
    if (!token) return setFailed(true);
    setBusy(true);
    setFailed(false);
    try {
      const answers = toSurveyAnswers(updateStyleQuizDraft({ budget }));
      const result = await submitStyleSurvey(token, answers);
      resetStyleQuizDraft();
      router.replace({ pathname: "/(shop)/style-quiz/done", params: { issued: result.couponIssued ? "1" : "0" } });
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <QuizStep
      step={4}
      title={t("onboarding.quiz.budgetTitle")}
      subtitle={t("onboarding.quiz.budgetSubtitle")}
      nextLabel={t("onboarding.quiz.finish")}
      busy={busy}
      onNext={finish}
      onSkip={skipQuiz}
    >
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {BUDGETS.map((b) => (
          <Chip
            key={b.minKrw}
            label={`${formatKrw(b.minKrw)}–${formatKrw(b.maxKrw)}`}
            selected={budget?.minKrw === b.minKrw}
            onPress={() => setBudget({ minKrw: b.minKrw, maxKrw: b.maxKrw })}
          />
        ))}
      </View>
      {failed ? <Txt variant="caption" tone={color.danger}>{t("onboarding.quiz.error")}</Txt> : null}
    </QuizStep>
  );
}
