import { Empty, Failed, GlassCard, Loading, Txt, formatKrw, space } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";
import { listFollowFeed } from "./likesApi";
import { useCursorList } from "./useCursorList";

/** Newest live products from followed shops. */
export function FollowFeed({ token }: { token: string }) {
  const { t } = useT();
  const list = useCursorList((cursor) => listFollowFeed(token, cursor), [token]);

  if (list.loading) return <Loading />;
  if (list.failed) return <Failed text={t("likes.error")} retryLabel={t("likes.retry")} onRetry={list.retry} />;
  if (list.items.length === 0) return <Empty text={t("likes.feedEmpty")} />;

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="title" accessibilityRole="header">{t("likes.feedTitle")}</Txt>
      {list.items.map((p) => (
        <GlassCard key={p.productId}>
          <Txt variant="caption" dim>{p.shopName}</Txt>
          <Txt variant="bodyLg" numberOfLines={2}>{p.title}</Txt>
          <Txt variant="caption" dim>{formatKrw(p.priceKrw)}</Txt>
        </GlassCard>
      ))}
      {list.hasMore ? <Txt variant="caption" dim>{t("likes.more")}</Txt> : null}
    </View>
  );
}
