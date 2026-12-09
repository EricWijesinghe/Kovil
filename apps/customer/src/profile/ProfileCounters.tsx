import { Press, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { listMyCoupons } from "../api/coupons";
import { getPointsBalance } from "../api/points";
import { usableCoupons } from "../coupons/couponMath";
import { useT } from "../i18n";
import { getLikeCount } from "../likes/likesApi";
import { counterText } from "./counterText";

interface Counts {
  points: number | null;
  coupons: number | null;
  wishlist: number | null;
}

const settled = <T,>(r: PromiseSettledResult<T>, pick: (v: T) => number): number | null =>
  r.status === "fulfilled" ? pick(r.value) : null;

/** Points, coupons and wishlist counters on the profile (prototype c-my). Each cell opens its own screen. */
export function ProfileCounters({ token }: { token: string }) {
  const { t } = useT();
  const [counts, setCounts] = useState<Counts>({ points: null, coupons: null, wishlist: null });

  useEffect(() => {
    let alive = true;
    Promise.allSettled([getPointsBalance(token), listMyCoupons(token), getLikeCount(token)]).then(
      ([points, coupons, wishlist]) => {
        if (!alive) return;
        setCounts({
          points: settled(points, (v) => v.balance),
          coupons: settled(coupons, (v) => usableCoupons(v, new Date()).length),
          wishlist: settled(wishlist, (v) => v),
        });
      },
    );
    return () => {
      alive = false;
    };
  }, [token]);

  const cells: {
    key: keyof Counts;
    label: string;
    href: "/(shop)/points" | "/(shop)/coupons" | "/(shop)/likes";
    value: number | null;
  }[] = [
    { key: "points", label: t("points.title"), href: "/(shop)/points", value: counts.points },
    { key: "coupons", label: t("promo.wallet.title"), href: "/(shop)/coupons", value: counts.coupons },
    { key: "wishlist", label: t("likes.title"), href: "/(shop)/likes", value: counts.wishlist },
  ];

  return (
    <View style={styles.row}>
      {cells.map((c) => (
        <Press
          key={c.key}
          onPress={() => router.push(c.href)}
          accessibilityLabel={`${c.label}, ${counterText(c.value)}`}
          style={styles.cell}
        >
          <Txt variant="title">{counterText(c.value)}</Txt>
          <Txt variant="caption" dim>
            {c.label}
          </Txt>
        </Press>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", justifyContent: "space-around", gap: space.sm },
  cell: { alignItems: "center", gap: space.xs, flex: 1 },
});
