import { Chip, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../../../src/i18n";
import { QuizStep } from "../../../src/quiz/QuizStep";
import { useQuizSkip } from "../../../src/quiz/useQuizSkip";
import { SIZE_SYSTEMS, getStyleQuizDraft, updateStyleQuizDraft } from "../../../src/quiz/styleQuizDraft";

const TOP_SIZES = ["0-2", "4-6", "8-10", "12"] as const;

/** Quiz 3 of 4: usual size in the member's own system. Optional; system and size are saved together. */
export default function StyleQuizSizeScreen() {
  const skipQuiz = useQuizSkip();
  const { t } = useT();
  const saved = getStyleQuizDraft();
  const [system, setSystem] = useState<string | null>(saved.sizeSystem);
  const [size, setSize] = useState<string | null>(saved.size);

  return (
    <QuizStep
      step={3}
      title={t("onboarding.quiz.sizeTitle")}
      subtitle={t("onboarding.quiz.sizeSubtitle")}
      onNext={() => {
        const complete = system !== null && size !== null;
        updateStyleQuizDraft({ sizeSystem: complete ? system : null, size: complete ? size : null });
        router.push("/(shop)/style-quiz/budget");
      }}
      onSkip={skipQuiz}
    >
      <Txt variant="caption" dim>{t("onboarding.quiz.sizeSystem")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {SIZE_SYSTEMS.map((code) => (
          <Chip key={code} label={code} selected={system === code} onPress={() => setSystem(code)} />
        ))}
      </View>
      <Txt variant="caption" dim>{t("onboarding.quiz.sizeTops")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {TOP_SIZES.map((code) => (
          <Chip key={code} label={code} selected={size === code} onPress={() => setSize(code)} />
        ))}
      </View>
    </QuizStep>
  );
}
