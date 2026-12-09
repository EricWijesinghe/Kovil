import { Button, GlassSheet, Txt, color, formatKrw, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { claimProductCoupon, listProductCoupons, type ProductCoupon } from "../api/coupons";
import { useT } from "../i18n";
import { unclaimed } from "./productClaim";

/** Product detail coupon sheet: coupons offered on this item, each with a Get action that turns into 'Received'. */
export function ProductCouponSheet({ visible, onClose, productId, token }: {
  visible: boolean;
  onClose: () => void;
  productId: string;
  token: string | null;
}) {
  const { t } = useT();
  const [coupons, setCoupons] = useState<ProductCoupon[] | null>(null);
  const [claimedIds, setClaimedIds] = useState<string[]>([]);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [failedIds, setFailedIds] = useState<string[]>([]);

  useEffect(() => {
    if (visible) void listProductCoupons(token, productId).then(setCoupons).catch(() => setCoupons([]));
  }, [visible, token, productId]);

  // Claims one coupon; a failure is kept per row so the sheet can say so inline.
  const claim = async (id: string): Promise<void> => {
    if (!token) return;
    try {
      await claimProductCoupon(token, id);
      setClaimedIds((ids) => [...ids, id]);
      setFailedIds((ids) => ids.filter((x) => x !== id));
    } catch {
      setFailedIds((ids) => (ids.includes(id) ? ids : [...ids, id]));
    }
  };

  const get = async (id: string) => {
    setBusyId(id);
    await claim(id);
    setBusyId(null);
  };

  // Claims the rest one by one, so a failure on one coupon does not stop the others.
  const getAll = async () => {
    setBusyId("all");
    for (const c of unclaimed(coupons ?? [], claimedIds)) await claim(c.id);
    setBusyId(null);
  };

  const pending = unclaimed(coupons ?? [], claimedIds);

  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={{ gap: space.md }}>
        <Txt variant="title">{t("coupon.product.title")}</Txt>
        {coupons === null ? <Txt dim>{t("coupon.product.loading")}</Txt> : null}
        {coupons !== null && coupons.length === 0 ? <Txt dim>{t("coupon.product.empty")}</Txt> : null}
        {pending.length > 1 ? (
          <Button label={t("coupon.product.getAll", { count: pending.length })} kind="glass" busy={busyId === "all"} onPress={() => void getAll()} />
        ) : null}
        {failedIds.length > 0 ? (
          <Txt variant="caption" tone={color.danger} accessibilityRole="alert">{t("coupon.product.claimError")}</Txt>
        ) : null}
        {(coupons ?? []).map((c) => {
          const received = c.claimed || claimedIds.includes(c.id);
          const value = c.kind === "FIXED" ? formatKrw(c.valueKrw ?? 0) : `${c.percent ?? 0}%`;
          return (
            <View key={c.id} style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center", gap: space.md }}>
              <View style={{ flex: 1, gap: 2 }}>
                <Txt variant="bodyLg" tone={color.savings.text}>{t("coupon.product.off", { value })}</Txt>
                <Txt variant="caption" dim>
                  {c.minSpendKrw > 0 ? t("promo.wallet.minSpend", { amount: formatKrw(c.minSpendKrw) }) : t("coupon.product.noMinimum")}
                </Txt>
                <Txt variant="caption" dim>{t("promo.wallet.expires", { date: new Date(c.endsAt).toLocaleDateString() })}</Txt>
              </View>
              {received ? (
                <Txt variant="caption" tone={color.textFaint} accessibilityLabel={t("coupon.product.received")}>{t("coupon.product.received")}</Txt>
              ) : (
                <Button label={t(failedIds.includes(c.id) ? "coupon.product.retry" : "coupon.product.get")} kind="glass" busy={busyId === c.id} onPress={() => void get(c.id)} />
              )}
            </View>
          );
        })}
      </View>
    </GlassSheet>
  );
}
