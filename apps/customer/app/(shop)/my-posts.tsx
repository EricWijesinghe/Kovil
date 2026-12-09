import { Button, Failed, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { listMyPosts, type CommunityPost, type CursorPage } from "../../src/community/communityApi";
import { MyPostCard } from "../../src/community/MyPostCard";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";

type LoadState = { status: "loading" } | { status: "error" } | { status: "ready"; items: CommunityPost[]; nextCursor: string | null };

/** The buyer's own community posts, newest first. Pages append on "load more". Edit and delete live on each card. */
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

  const replaceItem = (next: CommunityPost) => {
    if (state.status === "ready") setState({ ...state, items: state.items.map((p) => (p.id === next.id ? next : p)) });
  };
  const removeItem = (id: string) => {
    if (state.status === "ready") setState({ ...state, items: state.items.filter((p) => p.id !== id) });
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
      {state.status === "ready" && token
        ? state.items.map((p) => (
            <MyPostCard key={p.id} post={p} token={token} onChanged={replaceItem} onDeleted={removeItem} />
          ))
        : null}
      {state.status === "ready" && state.nextCursor ? (
        <Button label={t("mypage.posts.more")} kind="glass" busy={more} onPress={loadMore} />
      ) : null}
    </Screen>
  );
}
