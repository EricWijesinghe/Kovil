import { Button, Failed, GlassCard, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { listMyPosts, type CommunityPost, type CursorPage } from "../../src/community/communityApi";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";

type LoadState = { status: "loading" } | { status: "error" } | { status: "ready"; items: CommunityPost[]; nextCursor: string | null };

/** The buyer's own community posts, newest first. Pages append on "load more". */
export default function MyPostsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<LoadState>({ status: "loading" });
  const [more, setMore] = useState(false);

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    listMyPosts(token)
      .then((page: CursorPage<CommunityPost>) => setState({ status: "ready", items: page.items, nextCursor: page.nextCursor }))
      .catch(() => setState({ status: "error" }));
  }, [token]);
  useEffect(load, [load]);

  const loadMore = () => {
    if (!token || state.status !== "ready" || !state.nextCursor) return;
    const { items, nextCursor } = state;
    setMore(true);
    listMyPosts(token, nextCursor)
      .then((page) => setState({ status: "ready", items: [...items, ...page.items], nextCursor: page.nextCursor }))
      .catch(() => setState({ status: "error" }))
      .finally(() => setMore(false));
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("mypage.posts.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("mypage.posts.error")} retryLabel={t("c.retry")} onRetry={load} /> : null}
      {state.status === "ready" && state.items.length === 0 ? <Txt dim>{t("mypage.posts.empty")}</Txt> : null}
      {state.status === "ready"
        ? state.items.map((p) => (
            <GlassCard key={p.id}>
              <Txt variant="caption" dim>{t(`mypage.posts.kind.${p.kind}`)} · {p.createdAt.slice(0, 10)}</Txt>
              <Txt>{p.body}</Txt>
              <Txt variant="caption" dim>{t("mypage.posts.likes", { count: p.likeCount })} · {t("mypage.posts.comments", { count: p.commentCount })}</Txt>
            </GlassCard>
          ))
        : null}
      {state.status === "ready" && state.nextCursor ? (
        <Button label={t("mypage.posts.more")} kind="glass" busy={more} onPress={loadMore} />
      ) : null}
    </Screen>
  );
}
