import { Chip, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../../../src/i18n";
import { QuizStep } from "../../../src/quiz/QuizStep";
import { useQuizSkip } from "../../../src/quiz/useQuizSkip";
import { getStyleQuizDraft, updateStyleQuizDraft } from "../../../src/quiz/styleQuizDraft";

const CATEGORIES = ["outer", "knit", "dress", "pants", "skirts", "shoes", "bags", "skincare", "makeup", "hair"] as const;

/** Quiz 2 of 4: categories the member shops for. Optional. */
export default function StyleQuizCategoryScreen() {
  const skipQuiz = useQuizSkip();
  const { t } = useT();
  const [categories, setCategories] = useState<string[]>(getStyleQuizDraft().categories);
  const toggle = (code: string) =>
    setCategories((prev) => (prev.includes(code) ? prev.filter((c) => c !== code) : [...prev, code]));

  return (
    <QuizStep
      step={2}
      title={t("onboarding.quiz.categoryTitle")}
      subtitle={t("onboarding.quiz.categorySubtitle")}
      onNext={() => {
        updateStyleQuizDraft({ categories });
        router.push("/(shop)/style-quiz/size");
      }}
      onSkip={skipQuiz}
    >
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {CATEGORIES.map((code) => (
          <Chip
            key={code}
            label={t(`onboarding.quiz.category.${code}`)}
            selected={categories.includes(code)}
            onPress={() => toggle(code)}
          />
        ))}
      </View>
    </QuizStep>
  );
}
