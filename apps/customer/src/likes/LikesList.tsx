import { Button, Empty, Failed, GlassCard, ListSkeleton, Press, Price, Txt, color, formatKrw, space } from "@kovil/ui";
import { useRouter } from "expo-router";
import { View } from "react-native";
import { useT } from "../i18n";
import { listLiked } from "./likesApi";
import { isOnSale } from "./likeMath";
import { useCursorList } from "./useCursorList";

/** Wishlist: products the buyer liked, newest first. Sale price in pink; sold-out rows are greyed. */
export function LikesList({ token }: { token: string }) {
  const { t } = useT();
  const router = useRouter();
  const list = useCursorList((cursor) => listLiked(token, cursor), [token]);

  if (list.loading) return <ListSkeleton />;
  if (list.failed) return <Failed text={t("likes.error")} retryLabel={t("likes.retry")} onRetry={list.retry} />;
  if (list.items.length === 0) {
    return (
      <View style={{ gap: space.md }}>
        <Empty icon="heart" text={t("wishlist.empty")} />
        <Button label={t("wishlist.browse")} kind="glass" onPress={() => router.push("/")} />
      </View>
    );
  }

  const onSale = list.items.filter(isOnSale).length;

  return (
    <View style={{ gap: space.md }}>
      <View style={{ flexDirection: "row", justifyContent: "space-between" }}>
        <Txt variant="caption" dim>{t("wishlist.count", { count: list.items.length })}</Txt>
        {onSale > 0 ? <Txt variant="caption" tone={color.savings.text}>{t("wishlist.onSale", { count: onSale })}</Txt> : null}
      </View>
      {list.items.map((p) => (
        <Press key={p.productId} onPress={() => router.push(`/product/${p.productId}`)} accessibilityLabel={`${p.title}, ${formatKrw(p.priceKrw)}`}>
          <GlassCard style={{ opacity: p.status === "LIVE" ? 1 : 0.5 }}>
            <Txt variant="bodyLg" numberOfLines={2}>{p.title}</Txt>
            {p.status === "LIVE" ? (
              <Price krw={p.priceKrw} compareAtKrw={p.compareAtKrw ?? undefined} />
            ) : (
              <Txt variant="caption" dim>{`${formatKrw(p.priceKrw)} · ${t("likes.unavailable")}`}</Txt>
            )}
          </GlassCard>
        </Press>
      ))}
      {list.hasMore ? <Button label={t("likes.more")} kind="glass" onPress={list.more} /> : null}
    </View>
  );
}
