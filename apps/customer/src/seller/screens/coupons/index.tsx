import { Button, Empty, Failed, formatKrw, GlassCard, ListSkeleton, Screen, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { listSellerCoupons, stopSellerCoupon, type SellerCouponRow } from "../../../api/sellerCoupons";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { StopCouponSheet } from "../../coupons/StopCouponSheet";
import { discountText, displayStatus } from "../../coupons/logic";
import { SellerFadeIn } from "../../money/SellerFadeIn";
import { useAsyncData } from "../../money/useAsyncData";
import { listView } from "../../money/asyncView";

/** Seller coupons: one row per coupon with issued/used counts, totals and status (seller center). */
export default function SellerCoupons() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(listSellerCoupons, token);
  const [stopping, setStopping] = useState<SellerCouponRow | null>(null);
  const [busy, setBusy] = useState(false);
  const [stopFailed, setStopFailed] = useState(false);

  const confirmStop = async () => {
    if (!stopping || !token) return;
    setBusy(true);
    setStopFailed(false);
    try {
      await stopSellerCoupon(token, stopping.coupon.id);
      setStopping(null);
      reload();
    } catch {
      setStopFailed(true);
    } finally {
      setBusy(false);
    }
  };

  const view = listView(state);
  const rows = state.status === "ready" ? state.data : [];
  const now = new Date();
  return (
    <Screen>
      <Txt variant="title">{t("sellerCoupons.title")}</Txt>
      <Button label={t("sellerCoupons.create")} kind="primary" onPress={() => router.push("/(seller)/coupons/new")} />
      {stopFailed ? <Txt variant="caption" tone={color.danger}>{t("sellerCoupons.stop.failed")}</Txt> : null}
      {view === "loading" ? <ListSkeleton rows={3} /> : null}
      {view === "error" ? <Failed text={t("sellerCoupons.loadError")} retryLabel={t("sellerCoupons.retry")} onRetry={reload} /> : null}
      {view === "empty" ? <Empty text={t("sellerCoupons.empty")} /> : null}
      {view === "ready" ? (
        <SellerFadeIn>
          {rows.map((row) => {
            const { coupon } = row;
            const status = displayStatus(coupon, now);
            return (
              <GlassCard key={coupon.id}>
                <Txt variant="bodyLg">{coupon.name}</Txt>
                <Txt variant="caption" dim>{`${t("sellerCoupons.columns.discount")}: ${discountText(coupon, formatKrw)}`}</Txt>
                <Txt variant="caption" dim>{`${t("sellerCoupons.columns.issuance")}: ${t(`sellerCoupons.issuance.${coupon.issuance}`)}`}</Txt>
                <Txt variant="caption" dim>{`${t("sellerCoupons.columns.period")}: ${coupon.startsAt.slice(0, 10)} – ${coupon.endsAt.slice(0, 10)}`}</Txt>
                <Txt variant="caption" dim>{`${t("sellerCoupons.columns.issued")} ${row.issued} · ${t("sellerCoupons.columns.used")} ${row.used}`}</Txt>
                <Txt variant="caption" dim>{`${t("sellerCoupons.columns.totalDiscount")}: ${formatKrw(row.totalDiscountKrw)} · ${t("sellerCoupons.columns.orderSales")}: ${formatKrw(row.orderSalesKrw)}`}</Txt>
                <Txt variant="caption">{`${t("sellerCoupons.columns.status")}: ${t(`sellerCoupons.status.${status}`)}`}</Txt>
                {status === "ACTIVE" ? (
                  <Button label={t("sellerCoupons.stop.button")} kind="glass" onPress={() => setStopping(row)} />
                ) : null}
              </GlassCard>
            );
          })}
        </SellerFadeIn>
      ) : null}
      <StopCouponSheet
        visible={stopping !== null}
        busy={busy}
        onCancel={() => setStopping(null)}
        onConfirm={confirmStop}
      />
    </Screen>
  );
}
