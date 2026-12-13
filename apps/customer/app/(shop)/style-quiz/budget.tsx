import { Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { submitStyleSurvey } from "../../../src/api/styleSurvey";
import { BudgetSlider } from "../../../src/quiz/BudgetSlider";
import { DEFAULT_BUDGET } from "../../../src/quiz/budgetRange";
import { QuizStep } from "../../../src/quiz/QuizStep";
import { useQuizSkip } from "../../../src/quiz/useQuizSkip";
import {
  getStyleQuizDraft,
  resetStyleQuizDraft,
  toSurveyAnswers,
  updateStyleQuizDraft,
} from "../../../src/quiz/styleQuizDraft";


/** Quiz 4 of 4: per-item budget. Submitting here saves all four answers and issues the welcome coupon once. */
export default function StyleQuizBudgetScreen() {
  const { t } = useT();
  const skipQuiz = useQuizSkip();
  const { token } = useSession();
  const saved = getStyleQuizDraft().budget;
  const [budget, setBudget] = useState<{ minKrw: number; maxKrw: number }>(saved ?? DEFAULT_BUDGET);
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
      subtitle={t("quizHw.budgetSubtitle")}
      busy={busy}
      onNext={finish}
      onSkip={skipQuiz}
    >
      <BudgetSlider value={budget} onChange={setBudget} minLabel={t("quizHw.budgetMin")} maxLabel={t("quizHw.budgetMax")} />
      {failed ? <Txt variant="caption" tone={color.danger}>{t("onboarding.quiz.error")}</Txt> : null}
    </QuizStep>
  );
}
