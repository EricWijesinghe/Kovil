import { Chip, Field, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../../../src/i18n";
import { QuizStep } from "../../../src/quiz/QuizStep";
import { useQuizSkip } from "../../../src/quiz/useQuizSkip";
import { quizSizeLabel, TOP_REFERENCE } from "../../../src/catalog/sizeConversion";
import { WAIST_REFERENCE, cmToFeetInches, parseHeightCm, waistLabel } from "../../../src/quiz/sizeStep";
import { SIZE_SYSTEMS, getStyleQuizDraft, updateStyleQuizDraft, type SizeSystem } from "../../../src/quiz/styleQuizDraft";

/** Quiz 3 of 4: usual size in the member's own system. Optional; system and size are saved together. */
export default function StyleQuizSizeScreen() {
  const { t } = useT();
  const skipQuiz = useQuizSkip();
  const saved = getStyleQuizDraft();
  const [system, setSystem] = useState<SizeSystem | null>(saved.sizeSystem);
  const [size, setSize] = useState<string | null>(saved.size);
  const [waist, setWaist] = useState<string | null>(saved.waist);
  const [height, setHeight] = useState(saved.heightCm ? String(saved.heightCm) : "");
  const heightCm = parseHeightCm(height);

  return (
    <QuizStep
      step={3}
      title={t("onboarding.quiz.sizeTitle")}
      subtitle={t("onboarding.quiz.sizeSubtitle")}
      onNext={() => {
        const complete = system !== null && size !== null;
        updateStyleQuizDraft({
          sizeSystem: system !== null && (size !== null || waist !== null) ? system : null,
          size: complete ? size : null,
          waist: system !== null ? waist : null,
          heightCm,
        });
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
        {TOP_REFERENCE.map((ref) => (
          <Chip key={ref.size} label={quizSizeLabel(ref, system)} selected={size === ref.size} onPress={() => setSize(ref.size)} />
        ))}
      </View>
      <Txt variant="caption" dim>{t("quizHw.sizePants")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {WAIST_REFERENCE.map((w) => (
          <Chip key={w.waist} label={waistLabel(w)} selected={waist === w.waist} onPress={() => setWaist(w.waist)} />
        ))}
      </View>
      <Field
        label={t("quizHw.height")}
        value={height}
        onChangeText={setHeight}
        keyboardType="number-pad"
        maxLength={3}
        placeholder="165"
      />
      {heightCm ? <Txt variant="caption" dim>{`${heightCm} cm / ${cmToFeetInches(heightCm)}`}</Txt> : null}
    </QuizStep>
  );
}
