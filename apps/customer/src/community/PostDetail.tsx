import { Ionicons } from "@expo/vector-icons";
import { Button, Failed, Field, GlassCard, Loading, Press, Txt, color, space } from "@kovil/ui";
import { Image } from "expo-image";
import { useRouter } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { ApiError } from "../api/client";
import { getPointsPolicy, type PointsPolicy } from "../api/points";
import { useT } from "../i18n";
import { addComment, getPost, listComments, reportPost, setAuthorBlocked, setLiked, setSaved, type CommentView, type CommunityPost, type ReportReason } from "./communityApi";
import { PostReportSheet } from "./PostReportSheet";
import { languageName } from "./communityOptions";
import { MAX_COMMENT_CHARS, validateBody } from "./postDraft";
import { signInHref } from "../auth/signInHref";

/** Post detail: photo, body, tagged products, comments. Guests read; like, save, report and comment route to sign-in. */
export function PostDetail({ id, token }: { id: string; token: string | null }) {
  const { t, locale } = useT();
  const router = useRouter();
  const [notice, setNotice] = useState<string | null>(null);
  const [post, setPost] = useState<CommunityPost | null>(null);
  const [comments, setComments] = useState<CommentView[]>([]);
  const [draft, setDraft] = useState("");
  const [failed, setFailed] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const [reportOpen, setReportOpen] = useState(false);
  const [policy, setPolicy] = useState<PointsPolicy | null>(null);

  useEffect(() => {
    let live = true;
    Promise.all([getPost(token, id, locale), listComments(token, id, locale)])
      .then(([p, c]) => { if (live) { setPost(p); setComments(c.items); } })
      .catch(() => { if (live) setFailed(true); });
    return () => { live = false; };
  }, [id, token, locale, attempt]);

  useEffect(() => {
    if (!token) return;
    let live = true;
    // The reward hint is optional; without it the composer still works, so a failed lookup is not an error.
    getPointsPolicy(token).then((p) => { if (live) setPolicy(p); }).catch(() => undefined);
    return () => { live = false; };
  }, [token]);

  const requireSignIn = () => router.push(signInHref(`/(shop)/community/post/${id}`));
  const toggle = async (key: "likedByMe" | "savedByMe") => {
    if (!token) return requireSignIn();
    if (!post) return;
    const next = !post[key];
    setPost({ ...post, [key]: next, likeCount: key === "likedByMe" ? post.likeCount + (next ? 1 : -1) : post.likeCount });
    try {
      if (key === "likedByMe") await setLiked(token, id, next);
      else await setSaved(token, id, next);
    } catch {
      setPost(post);
      setNotice(t("community.err.action"));
    }
  };

  const send = async () => {
    if (!token) return requireSignIn();
    const v = validateBody(draft, MAX_COMMENT_CHARS);
    if (!v.ok) return setNotice(t(v.errorKey));
    try {
      await addComment(token, id, v.body, locale);
      setDraft("");
      setComments(((await listComments(token, id, locale)).items));
    } catch (e) {
      setNotice(e instanceof ApiError && e.status === 429 ? t("community.err.rate") : t("community.err.action"));
    }
  };

  /** Reports one reason and, when asked, blocks the author. Success returns to the community list; failure shows a notice. */
  const report = async (reason: ReportReason, block: boolean) => {
    if (!token) return requireSignIn();
    try {
      await reportPost(token, id, reason);
      if (block) await setAuthorBlocked(token, id, true);
      router.back();
    } catch {
      setNotice(t("community.err.action"));
    }
  };

  const retry = () => {
    setFailed(false);
    setPost(null);
    setAttempt((n) => n + 1);
  };
  if (failed) return <Failed text={t("community.error")} retryLabel={t("community.retry")} onRetry={retry} />;
  if (!post) return <Loading />;
  const isQuestion = post.kind === "QUESTION";
  return (
    <View style={{ gap: space.md }}>
      {post.mine ? null : (
        <View style={{ flexDirection: "row", justifyContent: "flex-end" }}>
          <Press accessibilityRole="button" accessibilityLabel={t("community.report.more")} onPress={() => (token ? setReportOpen(true) : requireSignIn())}>
            <Ionicons name="ellipsis-horizontal" size={24} color={color.text} />
          </Press>
        </View>
      )}
      <GlassCard>
        {post.photoKey?.startsWith("https://") ? <Image source={{ uri: post.photoKey }} style={{ width: "100%", aspectRatio: 4 / 5, borderRadius: 12 }} contentFit="cover" /> : null}
        <Txt variant="caption" dim>{post.authorName || t("community.author.unknown")}</Txt>
        {post.translatedFrom ? <Txt variant="caption" dim>{t("community.translatedFrom", { lang: languageName(post.translatedFrom) })}</Txt> : null}
        <Txt variant="bodyLg">{post.body}</Txt>
      </GlassCard>
      {post.products.map((p) => (
        <Press key={p.productId} accessibilityLabel={p.title} onPress={() => router.push({ pathname: "/(shop)/product/[id]", params: { id: p.productId } })}>
          <GlassCard>
            <Txt variant="bodyLg">{p.title}</Txt>
            <Txt variant="caption" dim>{p.priceKrw.toLocaleString("ko-KR")}</Txt>
          </GlassCard>
        </Press>
      ))}
      <View style={{ flexDirection: "row", gap: space.sm }}>
        <Button label={t(post.likedByMe ? "community.unlike" : "community.like", { count: post.likeCount })} kind="glass" onPress={() => toggle("likedByMe")} />
        <Button label={t(post.savedByMe ? "community.unsave" : "community.save")} kind="glass" onPress={() => toggle("savedByMe")} />
      </View>
      {notice ? <Txt variant="caption" dim>{notice}</Txt> : null}
      {comments.map((c) => (
        <GlassCard key={c.id}>
          <Txt variant="caption" dim>{c.authorName}{c.translatedFrom ? ` · ${t("community.translatedFrom", { lang: languageName(c.translatedFrom) })}` : ""}</Txt>
          <Txt variant="body">{c.body}</Txt>
        </GlassCard>
      ))}
      {isQuestion && policy ? <Txt variant="caption" dim>{t("community.answer.reward", { points: policy.commentPoints })}</Txt> : null}
      <Field placeholder={t(isQuestion ? "community.answer.placeholder" : "community.comment.placeholder")} value={draft} onChangeText={setDraft} maxLength={MAX_COMMENT_CHARS} />
      <Button label={t(isQuestion ? "community.answer.send" : "community.comment.send")} onPress={send} />
      <PostReportSheet visible={reportOpen} onClose={() => setReportOpen(false)} onSubmit={report} />
    </View>
  );
}
