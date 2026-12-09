import { Button, Field, GlassCard, Txt, space } from "@kovil/ui";
import { useRouter } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { ApiError } from "../api/client";
import { useT } from "../i18n";
import { createPost, type PostKind } from "./communityApi";
import { MAX_POST_CHARS, validateBody } from "./postDraft";

/** Write an OOTD post or a question. Requires a signed-in token; the caller guards the route. */
export function WritePost({ kind, token }: { kind: PostKind; token: string }) {
  const { t } = useT();
  const router = useRouter();
  const [body, setBody] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    const v = validateBody(body);
    if (!v.ok) return setError(t(v.errorKey));
    setBusy(true);
    setError(null);
    try {
      const created = await createPost(token, { kind, body: v.body, photoKey: null, productIds: [] });
      router.replace({ pathname: "/(shop)/community/post/[id]", params: { id: created.id } });
    } catch (e) {
      setError(e instanceof ApiError && e.status === 422 ? t("community.err.banned") : t("community.err.action"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="bodyLg">{t(kind === "OOTD" ? "community.write.ootdTitle" : "community.write.questionTitle")}</Txt>
      {kind === "OOTD" ? <Txt variant="caption" dim>{t("community.write.ootdReward")}</Txt> : null}
      <GlassCard>
        <Field placeholder={t("community.write.placeholder")} value={body} onChangeText={setBody} multiline maxLength={MAX_POST_CHARS} />
      </GlassCard>
      {error ? <Txt variant="caption">{error}</Txt> : null}
      <Button label={t("community.write.submit")} busy={busy} disabled={busy} onPress={submit} />
    </View>
  );
}
