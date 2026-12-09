import { Button, Field, GlassCard, Press, Txt, space } from "@kovil/ui";
import { useRouter } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { ApiError } from "../api/client";
import { useT } from "../i18n";
import { createPost, type PostKind } from "./communityApi";
import { MAX_POST_CHARS, validateBody } from "./postDraft";
import { formatPoints } from "./ootdRules";
import { TagPicker } from "./TagPicker";

/** Write an OOTD post or a question. Requires a signed-in token; the caller guards the route. */
export function WritePost({ kind, token }: { kind: PostKind; token: string }) {
  const { t } = useT();
  const router = useRouter();
  const [body, setBody] = useState("");
  const [tags, setTags] = useState<string[]>([]);
  // shortcut: no native photo picker in this build; uploadCommunityPhoto is the wiring point.
  const photoMediaId: string | null = null;
  const [showTags, setShowTags] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const isOotd = kind === "OOTD";

  const submit = async () => {
    const v = validateBody(body);
    if (!v.ok) return setError(t(v.errorKey));
    if (isOotd && !photoMediaId) return setError(t("community.write.photoRequired"));
    setBusy(true);
    setError(null);
    try {
      const created = await createPost(token, { kind, body: v.body, photoMediaId, productIds: isOotd ? tags : [] });
      router.replace({ pathname: "/(shop)/community/post/[id]", params: { id: created.id, earned: String(created.pointsEarned) } });
    } catch (e) {
      setError(e instanceof ApiError && e.status === 422 ? t("community.err.banned") : t("community.err.action"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="bodyLg">{t(isOotd ? "community.write.ootdTitle" : "community.write.questionTitle")}</Txt>
      {isOotd ? <Txt variant="caption" dim>{t("community.write.ootdReward", { points: formatPoints(1000) })}</Txt> : null}
      {isOotd ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("community.write.photo")}</Txt>
          <Txt variant="caption">{t("community.write.photoUnavailable")}</Txt>
        </GlassCard>
      ) : null}
      <GlassCard>
        <Field placeholder={t("community.write.placeholder")} value={body} onChangeText={setBody} multiline maxLength={MAX_POST_CHARS} />
      </GlassCard>
      {isOotd ? (
        <View style={{ gap: space.sm }}>
          <Txt variant="bodyLg">{t("community.write.tags")}</Txt>
          <Press accessibilityLabel={t("community.write.addTag")} onPress={() => setShowTags((open) => !open)}>
            <GlassCard>
              <Txt variant="caption">{t("community.write.addTag")}</Txt>
            </GlassCard>
          </Press>
          {showTags ? <TagPicker token={token} selected={tags} onChange={setTags} /> : null}
          <Txt variant="caption" dim>{t("community.write.tagCount", { count: tags.length })}</Txt>
        </View>
      ) : null}
      {error ? <Txt variant="caption">{error}</Txt> : null}
      <Button label={t("community.write.submit")} busy={busy} disabled={busy} onPress={submit} />
    </View>
  );
}
