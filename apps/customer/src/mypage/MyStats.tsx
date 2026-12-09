import { Press, Txt, color, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { listMyCoupons } from "../api/coupons";
import { getPointsBalance } from "../api/points";
import { useT } from "../i18n";
import { listLiked } from "../likes/likesApi";
import { usableCoupons } from "../coupons/couponMath";

const STATUS_STEPS = ["PAID", "PREPARING", "SHIPPED", "DELIVERED"] as const;

/** My page top: points, coupons and wishlist counts, then the order status row (P2-3). Counts are best-effort: a failed call shows an em dash. */
export function MyStats({ token }: { token: string }) {
  const { t } = useT();
  const [points, setPoints] = useState<string>("—");
  const [coupons, setCoupons] = useState<string>("—");
  const [wishlist, setWishlist] = useState<string>("—");

  useEffect(() => {
    let alive = true;
    void getPointsBalance(token).then((b) => alive && setPoints(String(b.balance))).catch(() => undefined);
    void listMyCoupons(token).then((c) => alive && setCoupons(String(usableCoupons(c, new Date()).length))).catch(() => undefined);
    void listLiked(token).then((p) => alive && setWishlist(String(p.items.length))).catch(() => undefined);
    return () => {
      alive = false;
    };
  }, [token]);

  const cells = [
    { label: t("points.title"), value: points, go: () => router.push("/(shop)/points") },
    { label: t("promo.wallet.title"), value: coupons, go: () => router.push("/(shop)/coupons") },
    { label: t("likes.title"), value: wishlist, go: () => router.push("/(shop)/likes") },
  ];

  return (
    <View style={{ gap: space.md }}>
      <View style={{ flexDirection: "row", gap: space.sm }}>
        {cells.map((c) => (
          <Press key={c.label} onPress={c.go} accessibilityRole="button" accessibilityLabel={c.label} style={{ flex: 1, padding: space.md, borderRadius: radius.lg, borderWidth: 1, borderColor: color.surface.calm.border, alignItems: "center", gap: space.xs }}>
            <Txt variant="title">{c.value}</Txt>
            <Txt variant="caption" dim>{c.label}</Txt>
          </Press>
        ))}
      </View>
      <View style={{ flexDirection: "row", gap: space.sm }}>
        {STATUS_STEPS.map((step) => (
          <Press key={step} onPress={() => router.push("/(shop)/orders")} accessibilityRole="button" accessibilityLabel={t(`order.status.${step}`)} style={{ flex: 1, alignItems: "center" }}>
            <Txt variant="caption">{t(`order.status.${step}`)}</Txt>
          </Press>
        ))}
      </View>
    </View>
  );
}
