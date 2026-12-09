import { Button, Chip, Field, GlassCard, Txt, space } from "@kovil/ui";
import { useRouter } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { ApiError } from "../api/client";
import { useT } from "../i18n";
import { createPost, type PostKind, type QuestionTopic } from "./communityApi";
import { TagPicker } from "./TagPicker";
import { QUESTION_TOPICS } from "./communityOptions";
import { MAX_POST_CHARS, validateBody } from "./postDraft";

/** Write an OOTD post or a question. Questions take a topic chip. Requires a signed-in token; the caller guards the route. */
export function WritePost({ kind, token }: { kind: PostKind; token: string }) {
  const { t, locale } = useT();
  const router = useRouter();
  const [body, setBody] = useState("");
  const [topic, setTopic] = useState<QuestionTopic | null>(null);
  const [tags, setTags] = useState<string[]>([]);
  const [showTags, setShowTags] = useState(false);
  // shortcut: no native photo picker in this build, so OOTD submit waits on a photo; the upload is not wired yet.
  const photoMediaId: string | null = null;
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    const v = validateBody(body);
    if (!v.ok) return setError(t(v.errorKey));
    setBusy(true);
    setError(null);
    try {
      if (kind === "OOTD" && !photoMediaId) return setError(t("community.write.photoRequired"));
      const created = await createPost(token, { kind, topic: kind === "QUESTION" ? topic : null, body: v.body, photoMediaId, productIds: kind === "OOTD" ? tags : [], lang: locale });
      router.replace({ pathname: "/(shop)/community/post/[id]", params: { id: created.id, earned: String(created.pointsEarned) } });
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
      {kind === "OOTD" ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("community.write.photo")}</Txt>
          <Txt variant="caption">{t("community.write.photoUnavailable")}</Txt>
        </GlassCard>
      ) : null}
      {kind === "QUESTION" ? (
        <View style={{ gap: space.sm }}>
          <Txt variant="caption" dim>{t("community.write.topicLabel")}</Txt>
          <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
            {QUESTION_TOPICS.map((k) => (
              <Chip key={k} label={t(`community.topics.${k}`)} selected={topic === k} onPress={() => setTopic(k)} />
            ))}
          </View>
        </View>
      ) : null}
      {kind === "OOTD" ? (
        <View style={{ gap: space.sm }}>
          <Txt variant="bodyLg">{t("community.write.tags")}</Txt>
          <Button label={t("community.write.addTag")} kind="glass" onPress={() => setShowTags((open) => !open)} />
          {showTags ? <TagPicker token={token} selected={tags} onChange={setTags} /> : null}
          <Txt variant="caption" dim>{t("community.write.tagCount", { count: tags.length })}</Txt>
        </View>
      ) : null}
      <GlassCard>
        <Field placeholder={t("community.write.placeholder")} value={body} onChangeText={setBody} multiline maxLength={MAX_POST_CHARS} />
      </GlassCard>
      {kind === "QUESTION" ? <Txt variant="caption" dim>{t("community.questionNote")}</Txt> : null}
      {error ? <Txt variant="caption">{error}</Txt> : null}
      <Button label={t("community.write.submit")} busy={busy} disabled={busy} onPress={submit} />
    </View>
  );
}
