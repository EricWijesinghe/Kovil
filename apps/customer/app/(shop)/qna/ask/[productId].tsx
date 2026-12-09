import { Button, Failed, Field, Icon, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Redirect, router, useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { askProductQuestion } from "../../../../src/api/qna";
import { useT } from "../../../../src/i18n";
import { questionErrorKey, QUESTION_MAX } from "../../../../src/qna/askDraft";
import { useSession } from "../../../../src/session/SessionProvider";
import { signInHref } from "../../../../src/auth/signInHref";

/** Ask a seller a question about a product. Secret questions are visible only to the seller and staff. */
export default function AskQuestionScreen() {
  const { t } = useT();
  const { productId = "" } = useLocalSearchParams<{ productId: string }>();
  const { token } = useSession();
  const [body, setBody] = useState("");
  const [secret, setSecret] = useState(false);
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  if (!token) return <Redirect href={signInHref(`/(shop)/qna/ask/${productId}`)} />;

  const submit = async () => {
    const key = questionErrorKey(body);
    setErrorKey(key);
    if (key) return;
    setBusy(true);
    try {
      await askProductQuestion(token, productId, { body: body.trim(), secret });
      router.back();
    } catch {
      setErrorKey("qna.err.generic");
    } finally {
      setBusy(false);
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("qna.askTitle")}</Txt>
      <Field
        label={t("qna.askLabel")}
        value={body}
        onChangeText={setBody}
        multiline
        maxLength={QUESTION_MAX}
        accessibilityLabel={t("qna.askLabel")}
        error={errorKey ? t(errorKey) : undefined}
      />
      <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
        <Press
          accessibilityRole="switch"
          accessibilityState={{ checked: secret }}
          accessibilityLabel={t("qna.secretToggle")}
          onPress={() => setSecret((s) => !s)}
        >
          <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
            <View style={{ width: 20, height: 20, borderRadius: 6, borderWidth: 1.5, borderColor: color.text, alignItems: "center", justifyContent: "center", backgroundColor: secret ? color.text : color.action.onBg }}>
              {secret ? <Icon name="check" size={14} color={color.action.onBg} /> : null}
            </View>
            <Txt>{t("qna.secretToggle")}</Txt>
          </View>
        </Press>
      </View>
      <Txt dim>{t("qna.secretHelp")}</Txt>
      {errorKey === "qna.err.generic" ? <Failed text={t("qna.err.generic")} retryLabel={t("qna.retry")} onRetry={submit} /> : null}
      <Button label={t("qna.submit")} busy={busy} disabled={busy} onPress={submit} />
    </Screen>
  );
}
