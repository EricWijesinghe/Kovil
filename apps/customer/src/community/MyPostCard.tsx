import { Button, Field, GlassCard, GlassSheet, Txt, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import type { PointsPolicy } from "../api/points";
import { useT } from "../i18n";
import { deletePost, editPost, type CommunityPost } from "./communityApi";
import { MAX_POST_CHARS, validateBody } from "./postDraft";
import { daysSince, pointsStillHeld } from "./ootdReward";

/** One of the buyer's own posts: edit the body inline, or delete after a confirmation that names any points taken back (C-66). */
export function MyPostCard({ post, token, policy, onChanged, onDeleted }: {
  post: CommunityPost; token: string; policy: PointsPolicy | null; onChanged: (next: CommunityPost) => void; onDeleted: (id: string) => void;
}) {
  const { t } = useT();
  const [now] = useState(() => Date.now());
  const held = policy !== null && pointsStillHeld(post, now, policy.reclaimWindowDays);
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState(post.body);
  const [confirming, setConfirming] = useState(false);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);

  const save = async () => {
    const v = validateBody(draft, MAX_POST_CHARS);
    if (!v.ok) return setNotice(t(v.errorKey));
    setBusy(true);
    try {
      await editPost(token, post.id, v.body);
      onChanged({ ...post, body: v.body });
      setEditing(false);
      setNotice(t("mypage.posts.saved"));
    } catch {
      setNotice(t("mypage.posts.failed"));
    } finally {
      setBusy(false);
    }
  };

  const remove = async () => {
    setBusy(true);
    try {
      await deletePost(token, post.id);
      onDeleted(post.id);
    } catch {
      setConfirming(false);
      setNotice(t("mypage.posts.failed"));
      setBusy(false);
    }
  };

  return (
    <GlassCard>
      <Txt variant="caption" dim>{t(`mypage.posts.kind.${post.kind}`)} · {post.createdAt.slice(0, 10)}</Txt>
      {held && policy ? <Txt variant="caption" dim>{t("mypage.posts.earned", { points: policy.ootdPoints.toLocaleString() })}</Txt> : null}
      {editing ? (
        <View style={{ gap: space.sm }}>
          <Field value={draft} onChangeText={setDraft} multiline maxLength={MAX_POST_CHARS} />
          <View style={{ flexDirection: "row", gap: space.sm }}>
            <Button label={t("mypage.posts.cancel")} kind="glass" onPress={() => { setDraft(post.body); setEditing(false); }} />
            <Button label={t("mypage.posts.save")} busy={busy} disabled={busy} onPress={() => void save()} />
          </View>
        </View>
      ) : (
        <Txt>{post.body}</Txt>
      )}
      <Txt variant="caption" dim>{t("mypage.posts.likes", { count: post.likeCount })} · {t("mypage.posts.comments", { count: post.commentCount })}</Txt>
      {notice ? <Txt variant="caption" dim>{notice}</Txt> : null}
      {editing ? null : (
        <View style={{ flexDirection: "row", gap: space.sm }}>
          <Button label={t("mypage.posts.edit")} kind="glass" onPress={() => { setDraft(post.body); setEditing(true); setNotice(null); }} />
          <Button label={t("mypage.posts.delete")} kind="glass" onPress={() => setConfirming(true)} />
        </View>
      )}
      <GlassSheet visible={confirming} onClose={() => setConfirming(false)}>
        <Txt variant="title">{t("mypage.posts.deleteTitle")}</Txt>
        <Txt>{held && policy
          ? t("mypage.posts.deleteBodyPoints", { points: policy.ootdPoints.toLocaleString(), days: daysSince(post.createdAt, now), window: policy.reclaimWindowDays })
          : t("mypage.posts.deleteBody")}</Txt>
        <View style={{ flexDirection: "row", gap: space.sm }}>
          <Button label={t("mypage.posts.cancel")} kind="glass" onPress={() => setConfirming(false)} />
          <Button label={t("mypage.posts.deleteConfirm")} kind="danger" busy={busy} disabled={busy} onPress={() => void remove()} />
        </View>
      </GlassSheet>
    </GlassCard>
  );
}
