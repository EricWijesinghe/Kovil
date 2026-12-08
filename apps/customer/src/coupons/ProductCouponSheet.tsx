import { Button, GlassSheet, Txt, color, formatKrw, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { claimProductCoupon, listProductCoupons, type ProductCoupon } from "../api/coupons";
import { useT } from "../i18n";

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

  useEffect(() => {
    if (visible) void listProductCoupons(token, productId).then(setCoupons).catch(() => setCoupons([]));
  }, [visible, token, productId]);

  const get = async (id: string) => {
    if (!token) return;
    setBusyId(id);
    try {
      await claimProductCoupon(token, id);
      setClaimedIds((ids) => [...ids, id]);
    } catch {
      // shortcut: failed claim leaves the row as Get; no inline error until the claim endpoint is wired.
    } finally {
      setBusyId(null);
    }
  };

  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={{ gap: space.md }}>
        <Txt variant="title">{t("coupon.product.title")}</Txt>
        {coupons !== null && coupons.length === 0 ? <Txt dim>{t("coupon.product.empty")}</Txt> : null}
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
                <Button label={t("coupon.product.get")} kind="glass" busy={busyId === c.id} onPress={() => void get(c.id)} />
              )}
            </View>
          );
        })}
      </View>
    </GlassSheet>
  );
}
