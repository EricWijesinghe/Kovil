import { Button, Chip, Field, GlassCard, Txt, space } from "@kovil/ui";
import { useRouter } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { uploadMediaAsset } from "../api/mediaUpload";
import { ApiError } from "../api/client";
import { PICK_PHOTOS } from "../chat/photoPicker";
import { useT } from "../i18n";
import { createPost, type PostKind, type QuestionTopic } from "./communityApi";
import { QUESTION_TOPICS } from "./communityOptions";
import { MAX_POST_CHARS, validateBody } from "./postDraft";
import { photoMissing, submitLabelKey } from "./writePostRules";

/** One photo per post: the server stores a single media id per post. */
const MAX_PHOTOS = 1;

/** Write an OOTD post or a question. Questions take a topic chip; OOTD needs a photo. Requires a signed-in token; the caller guards the route. */
export function WritePost({ kind, token }: { kind: PostKind; token: string }) {
  const { t, locale } = useT();
  const router = useRouter();
  const [body, setBody] = useState("");
  const [topic, setTopic] = useState<QuestionTopic | null>(null);
  const [photoId, setPhotoId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const attachPhoto = async () => {
    if (!PICK_PHOTOS) return;
    setError(null);
    try {
      const [file] = await PICK_PHOTOS(MAX_PHOTOS);
      if (!file) return;
      setBusy(true);
      setPhotoId(await uploadMediaAsset(token, "COMMUNITY", file));
    } catch {
      setError(t("community.err.photo"));
    } finally {
      setBusy(false);
    }
  };

  const submit = async () => {
    const v = validateBody(body);
    if (!v.ok) return setError(t(v.errorKey));
    if (photoMissing(kind, photoId)) return setError(t("community.write.photoRequired"));
    setBusy(true);
    setError(null);
    try {
      const created = await createPost(token, { kind, topic: kind === "QUESTION" ? topic : null, body: v.body, photoKey: photoId, productIds: [], lang: locale });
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
      {kind === "QUESTION" ? (
        <View style={{ gap: space.sm }}>
          <Txt variant="caption" dim>{t("community.topicLabel")}</Txt>
          <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
            {QUESTION_TOPICS.map((k) => (
              <Chip key={k} label={t(`community.topics.${k}`)} selected={topic === k} onPress={() => setTopic(k)} />
            ))}
          </View>
        </View>
      ) : null}
      <GlassCard>
        <Field placeholder={t("community.write.placeholder")} value={body} onChangeText={setBody} multiline maxLength={MAX_POST_CHARS} />
      </GlassCard>
      <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
        <Button label={t("community.write.addPhoto")} kind="glass" disabled={!PICK_PHOTOS || busy} onPress={attachPhoto} />
        <Txt variant="caption" dim>{`${photoId ? 1 : 0} / ${MAX_PHOTOS}`}</Txt>
      </View>
      {kind === "QUESTION" ? <Txt variant="caption" dim>{t("community.questionNote")}</Txt> : null}
      {error ? <Txt variant="caption">{error}</Txt> : null}
      <Button label={t(submitLabelKey(kind))} busy={busy} disabled={busy} onPress={submit} />
    </View>
  );
}
