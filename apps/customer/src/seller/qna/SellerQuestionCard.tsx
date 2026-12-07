import { Badge, Button, Field, GlassCard, Txt, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import type { QuestionView } from "../../api/qna";
import { useT } from "../../i18n";
import { questionErrorKey, QUESTION_MAX } from "../../qna/askDraft";

/** One question with an answer form. Answering again replaces the previous answer. */
export function SellerQuestionCard({ question: q, onAnswer }: { question: QuestionView; onAnswer: (body: string) => Promise<void> }) {
  const { t } = useT();
  const [draft, setDraft] = useState(q.answer ?? "");
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    const trimmed = draft.trim();
    const key = questionErrorKey(draft);
    setErrorKey(key);
    if (key) return;
    setBusy(true);
    try {
      await onAnswer(trimmed);
    } catch {
      setErrorKey("qna.err.generic");
    } finally {
      setBusy(false);
    }
  };

  return (
    <GlassCard>
      <View style={{ gap: space.sm }}>
        <View style={{ flexDirection: "row", gap: space.sm }}>
          <Badge label={q.status === "ANSWERED" ? t("qna.answered") : t("qna.waiting")} />
          {q.secret ? <Badge label={t("qna.secret")} /> : null}
        </View>
        <Txt>{q.body ?? ""}</Txt>
        <Field
          label={t("qna.answerLabel")}
          value={draft}
          onChangeText={setDraft}
          multiline
          maxLength={QUESTION_MAX}
          accessibilityLabel={t("qna.answerLabel")}
          error={errorKey ? t(errorKey) : undefined}
        />
        <Button label={t("qna.submitAnswer")} busy={busy} disabled={busy} onPress={submit} />
      </View>
    </GlassCard>
  );
}
