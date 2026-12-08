import { Button, Failed, formatKrw, GlassCard, GlassSheet, Loading, Screen, Txt, Badge, space } from "@kovil/ui";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { listSellerCoupons, stopSellerCoupon, type SellerCoupon } from "../../../api/sellerCoupons";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";

/** Seller coupon list: one row per coupon with issuance counts, discount totals and Stop (S2-11). */
export default function SellerCouponsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [coupons, setCoupons] = useState<SellerCoupon[] | null>(null);
  const [failed, setFailed] = useState(false);
  const [stopping, setStopping] = useState<SellerCoupon | null>(null);

  const reload = useCallback(() => {
    setFailed(false);
    listSellerCoupons(token).then(setCoupons, () => setFailed(true));
  }, [token]);
  useEffect(reload, [reload]);

  const confirmStop = async () => {
    if (!stopping) return;
    const target = stopping;
    setStopping(null);
    try {
      await stopSellerCoupon(token, target.id);
      reload();
    } catch {
      setFailed(true);
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("sellerCoupons.title")}</Txt>
      <Button label={t("sellerCoupons.create")} kind="primary" onPress={() => router.push("/(seller)/coupons/new")} />
      {failed ? <Failed text={t("sellerCoupons.loadFailed")} retryLabel={t("sellerCoupons.retry")} onRetry={reload} /> : null}
      {coupons === null && !failed ? <Loading /> : null}
      {coupons?.length === 0 ? <Txt dim>{t("sellerCoupons.empty")}</Txt> : null}
      {coupons?.map((c) => (
        <CouponRow key={c.id} coupon={c} onStop={() => setStopping(c)} />
      ))}
      <GlassSheet visible={stopping !== null} onClose={() => setStopping(null)}>
        <Txt variant="bodyLg">{t("sellerCoupons.stopTitle")}</Txt>
        <Txt dim>{t("sellerCoupons.stopBody")}</Txt>
        <Button label={t("sellerCoupons.stopConfirm")} kind="danger" onPress={confirmStop} />
        <Button label={t("sellerCoupons.stopKeep")} kind="glass" onPress={() => setStopping(null)} />
      </GlassSheet>
    </Screen>
  );
}

function CouponRow({ coupon: c, onStop }: { coupon: SellerCoupon; onStop: () => void }) {
  const { t } = useT();
  const discount = c.kind === "PERCENT" ? t("sellerCoupons.percentOff", { percent: c.percent ?? 0 }) : formatKrw(c.valueKrw ?? 0);
  return (
    <GlassCard>
      <View style={styles.head}>
        <Txt variant="bodyLg">{c.name}</Txt>
        <Badge label={t(`sellerCoupons.status.${c.status}`)} />
      </View>
      <Txt variant="caption" dim>
        {discount} · {t(`sellerCoupons.issuance.${c.issuance}`)} · {c.startsAt.slice(0, 10)} – {c.endsAt.slice(0, 10)}
      </Txt>
      <Txt variant="caption" dim>
        {t("sellerCoupons.counts", { issued: c.issuedCount, used: c.usedCount })} · {t("sellerCoupons.totalDiscount")} {formatKrw(c.totalDiscountKrw)}
      </Txt>
      <Txt variant="caption" dim>{t("sellerCoupons.couponSales")} {formatKrw(c.couponOrderSalesKrw)}</Txt>
      {c.status === "ACTIVE" || c.status === "SCHEDULED" ? (
        <Button label={t("sellerCoupons.stop")} kind="glass" onPress={onStop} />
      ) : null}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  head: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", gap: space.sm },
});
