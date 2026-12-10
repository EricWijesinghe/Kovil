import { Button, color, Failed, Field, formatKrw, GlassCard, LikeIcon, ListSkeleton, Press, Txt, space } from "@kovil/ui";
import { Image } from "expo-image";
import { useRouter } from "expo-router";
import { useEffect, useState } from "react";
import { ScrollView, View } from "react-native";
import { ApiError } from "../api/client";
import { TranslationChip } from "../components/TranslationChip";
import { useT } from "../i18n";
import { addComment, getPost, listComments, reportPost, setAuthorBlocked, setLiked, setSaved, type CommentView, type CommunityPost, type ProductTag, type ReportReason } from "./communityApi";
import { PostReportSheet } from "./PostReportSheet";
import { languageName } from "./communityOptions";
import { postBodyOf } from "./communityView";
import { COMMENT_REWARD_POINTS, commentNotice, formatPoints } from "./ootdRules";
import { MAX_COMMENT_CHARS, validateBody } from "./postDraft";
import { signInHref } from "../auth/signInHref";

/** Post detail: photo, body (translated, original on toggle), tagged products, comments. Guests read; like, save and comment route to sign-in. */
export function PostDetail({ id, token, earned }: { id: string; token: string | null; earned?: number | undefined }) {
  const { t, locale } = useT();
  const router = useRouter();
  const [notice, setNotice] = useState<string | null>(
    earned && earned > 0 ? t("community.post.earned", { points: formatPoints(earned) }) : null,
  );
  const [post, setPost] = useState<CommunityPost | null>(null);
  const [comments, setComments] = useState<CommentView[]>([]);
  const [draft, setDraft] = useState("");
  const [failed, setFailed] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const [reportOpen, setReportOpen] = useState(false);
  const [showOriginal, setShowOriginal] = useState(false);

  useEffect(() => {
    let live = true;
    setFailed(false);
    Promise.all([getPost(token, id, locale), listComments(token, id, locale)])
      .then(([p, c]) => { if (live) { setPost(p); setComments(c.items); } })
      .catch(() => { if (live) setFailed(true); });
    return () => { live = false; };
  }, [id, token, locale, attempt]);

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
      const created = await addComment(token, id, v.body, locale);
      const n = commentNotice(created);
      setDraft("");
      setNotice(t(n.key, n.params));
      setPost((p) => (p ? { ...p, commentCount: p.commentCount + 1 } : p));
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

  if (failed) return <Failed text={t("community.error")} retryLabel={t("community.retry")} onRetry={() => setAttempt((n) => n + 1)} />;
  if (!post) return <ListSkeleton rows={3} />;
  const pointsLabel = formatPoints(COMMENT_REWARD_POINTS);
  const commentPlaceholder = post.mine
    ? t("community.comment.placeholder")
    : t(post.kind === "QUESTION" ? "community.comment.placeholderAnswer" : "community.comment.placeholderPoints", { points: pointsLabel });
  return (
    <View style={{ gap: space.md }}>
      <GlassCard>
        {post.photoUrl ? <Image source={{ uri: post.photoUrl }} style={{ width: "100%", aspectRatio: 4 / 5, borderRadius: 12 }} contentFit="cover" /> : null}
        <Txt variant="caption" dim>{post.authorCountry ? `${post.authorCountry} · ` : ""}{post.authorName || t("community.author.unknown")}</Txt>
        {post.translatedFrom ? <Txt variant="caption" dim>{t("community.translatedFrom", { lang: languageName(post.translatedFrom) })}</Txt> : null}
        <Txt variant="bodyLg">{postBodyOf(post, showOriginal)}</Txt>
        {post.originalBody !== null ? <TranslationChip showOriginal={showOriginal} onToggle={() => setShowOriginal((v) => !v)} /> : null}
      </GlassCard>
      {post.products.length > 0 ? <TaggedProducts products={post.products} /> : null}
      <View style={{ flexDirection: "row", gap: space.sm, alignItems: "center" }}>
        <Press accessibilityLabel={t(post.likedByMe ? "community.unlike" : "community.like", { count: post.likeCount })} accessibilityState={{ selected: post.likedByMe }} onPress={() => toggle("likedByMe")}>
          <View style={{ flexDirection: "row", gap: space.xs, alignItems: "center" }}>
            <LikeIcon liked={post.likedByMe} size={24} fill={color.ink} stroke={color.ink} />
            <Txt variant="caption">{String(post.likeCount)}</Txt>
          </View>
        </Press>
        <Button label={t(post.savedByMe ? "community.unsave" : "community.save")} kind="glass" onPress={() => toggle("savedByMe")} />
      </View>
      {notice ? <Txt variant="caption" dim>{notice}</Txt> : null}
      {comments.map((c) => (
        <GlassCard key={c.id}>
          <Txt variant="caption" dim>{c.authorName}{c.translatedFrom ? ` · ${t("community.translatedFrom", { lang: languageName(c.translatedFrom) })}` : ""}</Txt>
          <Txt variant="body">{c.body}</Txt>
        </GlassCard>
      ))}
      <Field placeholder={commentPlaceholder} value={draft} onChangeText={setDraft} maxLength={MAX_COMMENT_CHARS} />
      <Button label={t("community.comment.send")} onPress={send} />
      {token && !post.mine ? (
        <Button label={t("community.report.open")} kind="glass" onPress={() => setReportOpen(true)} />
      ) : null}
      <PostReportSheet visible={reportOpen} onClose={() => setReportOpen(false)} onSubmit={report} />
    </View>
  );
}

/** Horizontal product cards with price and a shop shortcut; tagging a product is what earns the OOTD points. */
function TaggedProducts({ products }: { products: ProductTag[] }) {
  const { t } = useT();
  const router = useRouter();
  return (
    <View style={{ gap: space.sm }}>
      <Txt variant="bodyLg">{t("community.post.tagged")}</Txt>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm }}>
        {products.map((p) => (
          <Press
            key={p.productId}
            accessibilityLabel={`${p.title}, ${t("community.post.shop")}`}
            style={{ width: 200 }}
            onPress={() => router.push({ pathname: "/(shop)/product/[id]", params: { id: p.productId } })}
          >
            <GlassCard>
              <Txt variant="caption" numberOfLines={2}>{p.title}</Txt>
              <Txt variant="caption" dim>{formatKrw(p.priceKrw)}</Txt>
              <Txt variant="caption">{t("community.post.shop")} ›</Txt>
            </GlassCard>
          </Press>
        ))}
      </ScrollView>
    </View>
  );
}
