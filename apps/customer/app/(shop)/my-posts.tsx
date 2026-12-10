import { Button, Chip, Failed, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { getPointsPolicy, type PointsPolicy } from "../../src/api/points";
import { listMyPosts, type CommunityPost, type CursorPage } from "../../src/community/communityApi";
import { MyPostCard } from "../../src/community/MyPostCard";
import { kindForFilter, type MyPostsFilter } from "../../src/community/writePostRules";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";

type LoadState = { status: "loading" } | { status: "error" } | { status: "ready"; items: CommunityPost[]; nextCursor: string | null };

const FILTERS: readonly MyPostsFilter[] = ["all", "ootd", "questions"];

/** The buyer's own community posts, newest first, filtered by kind. Pages append on "load more". Edit and delete live on each card. */
export default function MyPostsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [filter, setFilter] = useState<MyPostsFilter>("all");
  const [state, setState] = useState<LoadState>({ status: "loading" });
  const [more, setMore] = useState(false);
  const [policy, setPolicy] = useState<PointsPolicy | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [attempt, setAttempt] = useState(0);
  useEffect(() => {
    if (!token) return;
    let live = true;
    listMyPosts(token, null, kindForFilter(filter))
      .then((page: CursorPage<CommunityPost>) => { if (live) setState({ status: "ready", items: page.items, nextCursor: page.nextCursor }); })
      .catch(() => { if (live) setState({ status: "error" }); });
    return () => { live = false; };
  }, [token, filter, attempt]);

  const selectFilter = (next: MyPostsFilter) => {
    setState({ status: "loading" });
    setFilter(next);
  };
  const retry = () => {
    setState({ status: "loading" });
    setAttempt((n) => n + 1);
  };

  useEffect(() => {
    if (!token) return;
    // The points badge and delete warning are extras; without the policy the cards still work.
    getPointsPolicy(token).then(setPolicy).catch(() => setPolicy(null));
  }, [token]);

  const loadMore = () => {
    if (!token || state.status !== "ready" || !state.nextCursor) return;
    const { items, nextCursor } = state;
    setMore(true);
    listMyPosts(token, nextCursor, kindForFilter(filter))
      .then((page) => setState({ status: "ready", items: [...items, ...page.items], nextCursor: page.nextCursor }))
      .catch(() => setState({ status: "error" }))
      .finally(() => setMore(false));
  };

  const replaceItem = (next: CommunityPost) => {
    if (state.status === "ready") setState({ ...state, items: state.items.map((p) => (p.id === next.id ? next : p)) });
  };
  const removeItem = (id: string) => {
    if (state.status === "ready") setState({ ...state, items: state.items.filter((p) => p.id !== id) });
    setNotice(t("mypage.posts.deleted"));
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("mypage.posts.title")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {FILTERS.map((f) => (
          <Chip key={f} label={t(`mypage.posts.filter.${f}`)} selected={filter === f} onPress={() => selectFilter(f)} />
        ))}
      </View>
      {notice ? <Txt variant="caption" dim>{notice}</Txt> : null}
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("mypage.posts.error")} retryLabel={t("c.retry")} onRetry={retry} /> : null}
      {state.status === "ready" && state.items.length === 0 ? <Txt dim>{t("mypage.posts.empty")}</Txt> : null}
      {state.status === "ready" && token
        ? state.items.map((p) => (
            <MyPostCard key={p.id} post={p} token={token} policy={policy} onChanged={replaceItem} onDeleted={removeItem} />
          ))
        : null}
      {state.status === "ready" && state.nextCursor ? (
        <Button label={t("mypage.posts.more")} kind="glass" busy={more} onPress={loadMore} />
      ) : null}
    </Screen>
  );
}
