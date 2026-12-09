import { Button, Chip, Field, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Redirect, router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { createCommunityQuestion } from "../../src/community/communityApi";
import { DEFAULT_QUESTION_TOPIC, QUESTION_TOPICS, questionTopicKey, type QuestionTopic } from "../../src/community/questionTopics";
import { useT } from "../../src/i18n";
import { questionErrorKey, QUESTION_MAX } from "../../src/qna/askDraft";
import { useSession } from "../../src/session/SessionProvider";

/** Ask the community (C-20): a question post any buyer can answer; it shows in each reader's language. */
export default function WriteQuestionScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [body, setBody] = useState("");
  const [topic, setTopic] = useState<QuestionTopic>(DEFAULT_QUESTION_TOPIC);
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);
  const [busy, setBusy] = useState(false);

  if (!token) return <Redirect href="/sign-in" />;

  const submit = async () => {
    const key = questionErrorKey(body);
    setErrorKey(key);
    if (key) return;
    setBusy(true);
    setFailed(false);
    try {
      await createCommunityQuestion(token, body.trim(), topic);
      router.back();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Screen>
      <View style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
        <Txt variant="headline" accessibilityRole="header">{t("shop.search.askTitle")}</Txt>
        <Press onPress={() => router.back()} accessibilityLabel={t("shop.close")}>
          <Txt variant="bodyLg">{t("shop.close")}</Txt>
        </Press>
      </View>
      <Txt variant="caption" dim>{t("shop.search.askTopic")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {QUESTION_TOPICS.map((k) => (
          <Chip key={k} label={t(questionTopicKey(k))} selected={topic === k} onPress={() => setTopic(k)} />
        ))}
      </View>
      <Field
        value={body}
        onChangeText={setBody}
        multiline
        maxLength={QUESTION_MAX}
        placeholder={t("shop.search.askPlaceholder")}
        accessibilityLabel={t("shop.search.askTitle")}
        error={errorKey ? t(errorKey) : undefined}
      />
      <Txt variant="caption" dim>{t("shop.search.askNote")}</Txt>
      {failed ? <Txt tone={color.danger}>{t("shop.search.askError")}</Txt> : null}
      <Button label={t("shop.search.askSubmit")} busy={busy} onPress={submit} />
    </Screen>
  );
}
