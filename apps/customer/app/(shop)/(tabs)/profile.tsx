import { Button, Chip, GlassCard, GlassSheet, Press, Screen, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { listMyCoupons } from "../../../src/api/coupons";
import { getPointsBalance } from "../../../src/api/points";
import { listLiked } from "../../../src/likes/likesApi";
import { LanguageRows } from "../../../src/i18n/LanguageRows";
import type { Locale } from "../../../src/i18n/resolve";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { usableCoupons } from "../../../src/coupons/couponMath";
import { ORDER_FILTERS, orderFilterParam, type OrderFilter } from "../../../src/orders/status";
import { wishlistCountLabel } from "../../../src/profile/myStats";

type Stats = { points: string; coupons: string; wishlist: string };

/** Account hub: stat cells (points, coupons, wishlist), order status line, language picker (21 locales, ADR-029), seller entry for SELLER role. */
export default function ProfileScreen() {
  const { t, locale, setLocale } = useT();
  const { me, hasRole, end, token } = useSession();
  const [picking, setPicking] = useState(false);
  const [stats, setStats] = useState<Stats | null>(null);
  const pick = (l: Locale) => { setLocale(l); setPicking(false); };

  useEffect(() => {
    if (!token) return;
    Promise.all([getPointsBalance(token), listMyCoupons(token), listLiked(token)])
      .then(([points, coupons, liked]) => setStats({
        points: points.balance.toLocaleString(),
        coupons: String(usableCoupons(coupons, new Date()).length),
        wishlist: wishlistCountLabel(liked),
      }))
      .catch(() => setStats(null));
  }, [token]);

  // Order status chips open the order list pre-filtered (C-67); All and Cancelled are on the list itself.
  const orderLine: OrderFilter[] = ORDER_FILTERS.filter((f) => f !== "ALL" && f !== "CANCELLED");
  const cells: Array<{ key: "points" | "coupons" | "wishlist"; route: "/(shop)/points" | "/(shop)/coupons" | "/(shop)/likes" }> = [
    { key: "points", route: "/(shop)/points" },
    { key: "coupons", route: "/(shop)/coupons" },
    { key: "wishlist", route: "/(shop)/likes" },
  ];
  return (
    <Screen>
      <Txt variant="title">{t("shop.account")}</Txt>
      <GlassCard>
        {me ? (
          <>
            <Txt variant="bodyLg">{me.name}</Txt>
            <View style={{ flexDirection: "row", gap: space.sm }}>
              {cells.map((c) => (
                <Press key={c.key} onPress={() => router.push(c.route)} accessibilityRole="button" accessibilityLabel={t(`mypage.stats.${c.key}`)} style={{ flex: 1 }}>
                  <GlassCard>
                    <Txt variant="bodyLg">{stats ? stats[c.key] : "—"}</Txt>
                    <Txt variant="caption" dim>{t(`mypage.stats.${c.key}`)}</Txt>
                  </GlassCard>
                </Press>
              ))}
            </View>
            <View accessibilityRole="tablist" style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
              {orderLine.map((f) => (
                <Chip key={f} label={t(`order.filter.${f.toLowerCase()}`)} selected={false} onPress={() => router.push({ pathname: "/(shop)/orders", params: { status: orderFilterParam(f) } })} />
              ))}
            </View>
            <Button label={t("mypage.profile.account")} kind="glass" onPress={() => router.push("/(shop)/account")} />
            <Button label={t("mypage.profile.addresses")} kind="glass" onPress={() => router.push("/(shop)/account/addresses")} />
            <Button label={t("mypage.profile.posts")} kind="glass" onPress={() => router.push("/(shop)/my-posts")} />
            <Button label={t("notify.title")} kind="glass" onPress={() => router.push("/(shop)/settings/notifications")} />
            <Button label={t("returns.title")} kind="glass" onPress={() => router.push("/(shop)/returns")} />
            <Button label={t("points.title")} kind="glass" onPress={() => router.push("/(shop)/points")} />
            <Button label={t("referral.title")} kind="glass" onPress={() => router.push("/(shop)/referral")} />
            <Button label={t("promo.wallet.title")} kind="glass" onPress={() => router.push("/(shop)/coupons")} />
            <Button label={t("likes.title")} kind="glass" onPress={() => router.push("/(shop)/likes")} />
            <Button label={t("likes.followTitle")} kind="glass" onPress={() => router.push("/(shop)/following")} />
            <Button label={t("inbox.title")} kind="glass" onPress={() => router.push("/(shop)/inbox")} />
            <Button label={t("timeDeal.title")} kind="glass" onPress={() => router.push("/(shop)/deals")} />
            <Button label={t("fit.title")} kind="glass" onPress={() => router.push("/(shop)/settings/fit-profile")} />
            <Button label={t("legal.title")} kind="glass" onPress={() => router.push("/(shop)/settings/legal")} />
            <Button label={t("support.helpTitle")} kind="glass" onPress={() => router.push("/(shop)/support")} />
            <Button label={t("shop.signOut")} kind="glass" onPress={end} />
          </>
        ) : (
          <>
            <Txt dim>{t("shop.signInPrompt")}</Txt>
            <Button label={t("shop.signIn")} onPress={() => router.push("/(auth)/sign-in")} />
          </>
        )}
      </GlassCard>
      {hasRole("SELLER") ? (
        <Press onPress={() => router.push("/(seller)/dashboard")} accessibilityLabel={t("shop.sellerMode")}>
          <GlassCard><Txt variant="bodyLg">{t("shop.sellerMode")}</Txt></GlassCard>
        </Press>
      ) : null}
      <Press onPress={() => router.push("/(shop)/settings")} accessibilityLabel={t("mypage.profile.settings")}>
        <GlassCard><Txt variant="bodyLg">{t("mypage.profile.settings")}</Txt></GlassCard>
      </Press>
      <Press onPress={() => setPicking(true)} accessibilityLabel={t("shop.language")}>
        <GlassCard>
          <Txt variant="caption" dim>{t("shop.language")}</Txt>
          <Txt variant="bodyLg">{t(`shop.localeName.${locale}`)}</Txt>
        </GlassCard>
      </Press>
      <GlassSheet visible={picking} onClose={() => setPicking(false)}>
        <Txt variant="title">{t("shop.language")}</Txt>
        <LanguageRows selected={locale} onSelect={pick} />
      </GlassSheet>
    </Screen>
  );
}
