import { Button, color, formatKrw, GlassCard, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { listSellerCoupons, stopSellerCoupon, type SellerCouponRow } from "../../../api/sellerCoupons";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { StopCouponSheet } from "../../coupons/StopCouponSheet";
import { discountText, displayStatus } from "../../coupons/logic";

/** Seller coupons: one row per coupon with issued/used counts, totals and status (seller center). */
export default function SellerCoupons() {
  const { t } = useT();
  const { token } = useSession();
  const [rows, setRows] = useState<SellerCouponRow[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [stopping, setStopping] = useState<SellerCouponRow | null>(null);
  const [busy, setBusy] = useState(false);

  const reload = () => listSellerCoupons(token).then(setRows, () => setError(t("sellerCoupons.loadError")));
  useEffect(() => {
    reload();
  }, [token]);

  const confirmStop = async () => {
    if (!stopping) return;
    setBusy(true);
    try {
      await stopSellerCoupon(token, stopping.coupon.id);
      setStopping(null);
      await reload();
    } catch {
      setError(t("sellerCoupons.stop.failed"));
    } finally {
      setBusy(false);
    }
  };

  const now = new Date();
  return (
    <Screen>
      <Txt variant="title">{t("sellerCoupons.title")}</Txt>
      <Button label={t("sellerCoupons.create")} kind="primary" onPress={() => router.push("/(seller)/coupons/new")} />
      {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
      {rows.length === 0 && !error ? <Txt variant="caption" dim>{t("sellerCoupons.empty")}</Txt> : null}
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
      <StopCouponSheet
        visible={stopping !== null}
        busy={busy}
        onCancel={() => setStopping(null)}
        onConfirm={confirmStop}
      />
    </Screen>
  );
}
