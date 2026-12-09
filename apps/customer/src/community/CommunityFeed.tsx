import { Button, Chip, Empty, Failed, GlassCard, ListSkeleton, Press, Txt, space } from "@kovil/ui";
import { Image } from "expo-image";
import { useRouter } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../i18n";
import { useLoginGate } from "../auth/LoginSheet";
import { listPosts, type CommunityPost, type PostKind, type QuestionTopic } from "./communityApi";
import { QUESTION_TOPICS } from "./communityOptions";
import { useCursorList } from "../likes/useCursorList";

/** Buyer community: OOTD grid and questions (filterable by topic). Guests browse; signing in unlocks writes. */
export function CommunityFeed({ token }: { token: string | null }) {
  const { t, locale } = useT();
  const router = useRouter();
  const requireLogin = useLoginGate();
  const [kind, setKind] = useState<PostKind>("OOTD");
  const [topic, setTopic] = useState<QuestionTopic | null>(null);
  const list = useCursorList((cursor) => listPosts(token, kind, cursor, kind === "QUESTION" ? topic : null, locale), [token, kind, topic, locale]);

  return (
    <View style={{ gap: space.md }}>
      {token ? null : (
        <GlassCard>
          <Txt variant="bodyLg">{t("community.guest.title")}</Txt>
          <Txt variant="caption" dim>{t("community.guest.body")}</Txt>
          <Button label={t("community.guest.signIn")} kind="glass" onPress={() => requireLogin()} />
        </GlassCard>
      )}
      <Button label={t(kind === "OOTD" ? "community.write.ootd" : "community.write.question")} kind="glass" onPress={() => (token ? router.push(kind === "OOTD" ? "/(shop)/community/write" : "/(shop)/community/write-question") : requireLogin(kind === "OOTD" ? "/(shop)/community/write" : "/(shop)/community/write-question"))} />
      <View style={{ flexDirection: "row", gap: space.sm }}>
        <Chip label={t("community.tabs.ootd")} selected={kind === "OOTD"} onPress={() => setKind("OOTD")} />
        <Chip label={t("community.tabs.questions")} selected={kind === "QUESTION"} onPress={() => setKind("QUESTION")} />
      </View>
      {kind === "QUESTION" ? (
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
          <Chip label={t("community.topics.all")} selected={topic === null} onPress={() => setTopic(null)} />
          {QUESTION_TOPICS.map((k) => (
            <Chip key={k} label={t(`community.topics.${k}`)} selected={topic === k} onPress={() => setTopic(k)} />
          ))}
        </View>
      ) : null}
      {list.loading ? <ListSkeleton /> : null}
      {!list.loading && list.failed ? <Failed text={t("community.error")} retryLabel={t("community.retry")} onRetry={list.retry} /> : null}
      {!list.loading && !list.failed && list.items.length === 0 ? (
        <Empty icon="chat" text={kind === "OOTD" ? t("community.empty.ootd") : t("community.empty.questions")} />
      ) : null}
      {!list.loading && !list.failed && list.items.length > 0 ? (
        kind === "OOTD" ? <OotdGrid posts={list.items} /> : <QuestionList posts={list.items} />
      ) : null}
      {list.hasMore ? <Button label={t("community.more")} kind="glass" onPress={list.more} /> : null}
    </View>
  );
}

/** Two columns of 4:5 photo cards. Posts without a usable photo show a neutral tile. */
function OotdGrid({ posts }: { posts: CommunityPost[] }) {
  const { t } = useT();
  const router = useRouter();
  return (
    <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
      {posts.map((p) => (
        <Press key={p.id} accessibilityLabel={`${p.authorName}, ${t("community.likes", { count: p.likeCount })}`} style={{ width: "48%" }} onPress={() => router.push(`/(shop)/community/post/${p.id}`)}>
          <GlassCard>
            <View style={{ aspectRatio: 4 / 5, borderRadius: 12, overflow: "hidden" }}>
              {p.photoKey?.startsWith("https://") ? <Image source={{ uri: p.photoKey }} style={{ flex: 1 }} contentFit="cover" /> : null}
            </View>
            <Txt variant="caption">{p.authorName || t("community.author.unknown")}</Txt>
            <Txt variant="caption" dim>{t("community.likes", { count: p.likeCount })}</Txt>
          </GlassCard>
        </Press>
      ))}
    </View>
  );
}

/** Question rows: topic, body (already translated for this reader), answer count, and a translated badge. */
function QuestionList({ posts }: { posts: CommunityPost[] }) {
  const { t } = useT();
  const router = useRouter();
  return (
    <View style={{ gap: space.md }}>
      {posts.map((p) => (
        <Press key={p.id} onPress={() => router.push(`/(shop)/community/post/${p.id}`)}>
          <GlassCard>
            <Txt variant="caption" dim>{p.topic ? t(`community.topics.${p.topic}`) : t("community.topics.OTHER")} · {p.authorName || t("community.author.unknown")}</Txt>
            <Txt variant="bodyLg" numberOfLines={3}>{p.body}</Txt>
            <Txt variant="caption" dim>
              {t("community.answers", { count: p.commentCount })}
              {p.translatedFrom ? ` · ${t("community.translated")}` : ""}
            </Txt>
          </GlassCard>
        </Press>
      ))}
    </View>
  );
}
