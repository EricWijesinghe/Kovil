import { Button, Field, GlassCard, Press, Price, Txt, space } from "@kovil/ui";
import { Image } from "expo-image";
import { useRouter } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { ApiError } from "../api/client";
import { LoginSheet } from "../auth/LoginSheet";
import { TranslationChip } from "../components/TranslationChip";
import { useT } from "../i18n";
import { addComment, getPost, listComments, reportPost, setAuthorBlocked, setLiked, setSaved, type CommentView, type CommunityPost, type ReportReason } from "./communityApi";
import { PostReportSheet } from "./PostReportSheet";
import { languageName } from "./communityOptions";
import { postBodyOf } from "./communityView";
import { MAX_COMMENT_CHARS, validateBody } from "./postDraft";

/** Post detail: photo, body (translated, original on toggle), tagged products, comments. Guests read; like, save and comment open the login sheet. */
export function PostDetail({ id, token }: { id: string; token: string | null }) {
  const { t, locale } = useT();
  const router = useRouter();
  const [notice, setNotice] = useState<string | null>(null);
  const [post, setPost] = useState<CommunityPost | null>(null);
  const [comments, setComments] = useState<CommentView[]>([]);
  const [draft, setDraft] = useState("");
  const [failed, setFailed] = useState(false);
  const [reportOpen, setReportOpen] = useState(false);
  const [loginOpen, setLoginOpen] = useState(false);
  const [showOriginal, setShowOriginal] = useState(false);

  useEffect(() => {
    let live = true;
    Promise.all([getPost(token, id, locale), listComments(token, id, locale)])
      .then(([p, c]) => { if (live) { setPost(p); setComments(c.items); } })
      .catch(() => { if (live) setFailed(true); });
    return () => { live = false; };
  }, [id, token, locale]);

  const requireSignIn = () => setLoginOpen(true);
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

  /** Reports one reason and, when asked, blocks the author. Failures show a notice; the sheet closes either way. */
  const report = async (reason: ReportReason, block: boolean) => {
    if (!token) return requireSignIn();
    try {
      await reportPost(token, id, reason);
      if (block) await setAuthorBlocked(token, id, true);
      setNotice(t(block ? "community.block.done" : "community.report.done"));
      if (block) router.back();
    } catch {
      setNotice(t("community.err.action"));
    }
  };

  if (failed) return <Txt variant="bodyLg">{t("community.error")}</Txt>;
  if (!post) return null;
  return (
    <View style={{ gap: space.md }}>
      <GlassCard>
        {post.photoKey?.startsWith("https://") ? <Image source={{ uri: post.photoKey }} style={{ width: "100%", aspectRatio: 4 / 5, borderRadius: 12 }} contentFit="cover" /> : null}
        <Txt variant="caption" dim>{post.authorName || t("community.author.unknown")}</Txt>
        {post.translatedFrom ? <Txt variant="caption" dim>{t("community.translatedFrom", { lang: languageName(post.translatedFrom) })}</Txt> : null}
        <Txt variant="bodyLg">{postBodyOf(post, showOriginal)}</Txt>
        {post.originalBody !== null ? <TranslationChip showOriginal={showOriginal} onToggle={() => setShowOriginal((v) => !v)} /> : null}
      </GlassCard>
      {post.products.map((p) => (
        <Press key={p.productId} accessibilityLabel={p.title} onPress={() => router.push({ pathname: "/(shop)/product/[id]", params: { id: p.productId } })}>
          <GlassCard>
            <Txt variant="bodyLg">{p.title}</Txt>
            <Price krw={p.priceKrw} />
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
      <Field placeholder={t("community.comment.placeholder")} value={draft} onChangeText={setDraft} maxLength={MAX_COMMENT_CHARS} />
      <Button label={t("community.comment.send")} onPress={send} />
      {token && !post.mine ? (
        <Button label={t("community.report.open")} kind="glass" onPress={() => setReportOpen(true)} />
      ) : null}
      <PostReportSheet visible={reportOpen} onClose={() => setReportOpen(false)} onSubmit={report} />
      <LoginSheet visible={loginOpen} onClose={() => setLoginOpen(false)} />
    </View>
  );
}
