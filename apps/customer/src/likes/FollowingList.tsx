import { Button, Empty, Failed, GlassCard, Loading, Txt, space } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";
import { listFollowed, setFollowing } from "./likesApi";
import { useCursorList } from "./useCursorList";

/** Shops the buyer follows. Unfollow reloads the list from the server. */
export function FollowingList({ token }: { token: string }) {
  const { t } = useT();
  const list = useCursorList((cursor) => listFollowed(token, cursor), [token]);

  if (list.loading) return <Loading />;
  if (list.failed) return <Failed text={t("likes.error")} retryLabel={t("likes.retry")} onRetry={list.retry} />;
  if (list.items.length === 0) return <Empty text={t("likes.followEmpty")} />;

  const unfollow = (shopId: string) => void setFollowing(token, shopId, false).then(list.retry).catch(() => undefined);

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="title" accessibilityRole="header">{t("likes.followTitle")}</Txt>
      {list.items.map((s) => (
        <GlassCard key={s.shopId}>
          <Txt variant="bodyLg">{s.shopName}</Txt>
          <Txt variant="caption" dim>{t("likes.followers", { count: s.followerCount })}</Txt>
          <Button label={t("likes.unfollow")} kind="glass" onPress={() => unfollow(s.shopId)} />
        </GlassCard>
      ))}
      {list.hasMore ? <Button label={t("likes.more")} kind="glass" onPress={list.more} /> : null}
    </View>
  );
}
