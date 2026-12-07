import { Button, Empty, Failed, GlassCard, ListSkeleton, Press, Txt, formatKrw, space } from "@kovil/ui";
import { useRouter } from "expo-router";
import { View } from "react-native";
import { useT } from "../i18n";
import { listLiked } from "./likesApi";
import { useCursorList } from "./useCursorList";

/** Wishlist: products the buyer liked, newest first. Tap opens the product. */
export function LikesList({ token }: { token: string }) {
  const { t } = useT();
  const router = useRouter();
  const list = useCursorList((cursor) => listLiked(token, cursor), [token]);

  if (list.loading) return <ListSkeleton />;
  if (list.failed) return <Failed text={t("likes.error")} retryLabel={t("likes.retry")} onRetry={list.retry} />;
  if (list.items.length === 0) return <Empty icon="heart" text={t("likes.empty")} />;

  return (
    <View style={{ gap: space.md }}>
      {list.items.map((p) => (
        <Press key={p.productId} onPress={() => router.push(`/product/${p.productId}`)} accessibilityLabel={`${p.title}, ${formatKrw(p.priceKrw)}`}>
          <GlassCard>
            <Txt variant="bodyLg" numberOfLines={2}>{p.title}</Txt>
            <Txt variant="caption" dim>
              {p.status === "LIVE" ? formatKrw(p.priceKrw) : `${formatKrw(p.priceKrw)} · ${t("likes.unavailable")}`}
            </Txt>
          </GlassCard>
        </Press>
      ))}
      {list.hasMore ? <Button label={t("likes.more")} kind="glass" onPress={list.more} /> : null}
    </View>
  );
}
