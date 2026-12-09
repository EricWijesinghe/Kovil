import { Button, GlassSheet, Icon, Press, Txt, color, formatKrw, space } from "@kovil/ui";
import { View } from "react-native";
import type { WalletCoupon } from "../api/coupons";
import { useT } from "../i18n";
import { toggleCoupon } from "./couponMath";
import { couponBlockReason, selectedDiscountKrw } from "./sheetMath";

/** Checkout coupon sheet: best combo is preselected, ineligible coupons stay grey with the reason. */
export function CouponSheet({ visible, onClose, coupons, selected, itemsKrw, onChange }: {
  visible: boolean;
  onClose: () => void;
  coupons: WalletCoupon[];
  selected: string[];
  itemsKrw: number;
  onChange: (next: string[]) => void;
}) {
  const { t } = useT();
  const applied = selectedDiscountKrw(coupons, selected, itemsKrw);
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={{ gap: space.sm }}>
        <Txt variant="title">{t("promo.checkout.applyTitle")}</Txt>
        {coupons.length === 0 ? <Txt dim>{t("promo.checkout.none")}</Txt> : null}
        {coupons.map((c) => {
          const on = selected.includes(c.id);
          const blocked = couponBlockReason(c, itemsKrw) !== null;
          const slot = c.funding === "PLATFORM" ? t("promo.checkout.platformSlot") : t("promo.checkout.sellerSlot");
          const value = c.kind === "FIXED" ? formatKrw(c.valueKrw ?? 0) : `${c.percent ?? 0}%`;
          return (
            <Press
              key={c.id}
              disabled={blocked}
              onPress={() => onChange(toggleCoupon(selected, c, coupons))}
              accessibilityRole="checkbox"
              accessibilityState={{ checked: on, disabled: blocked }}
              accessibilityLabel={`${c.name}, ${slot}`}
            >
              <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center", paddingVertical: space.xs }}>
                <View style={{ flex: 1, gap: 2 }}>
                  <Txt variant="bodyLg" tone={blocked ? color.textFaint : on ? color.savings.text : undefined}>{c.name}</Txt>
                  <Txt variant="caption" dim>{slot}</Txt>
                  {blocked ? (
                    <Txt variant="caption" tone={color.danger}>
                      {t("promo.checkout.belowMin", { amount: formatKrw(c.minSpendKrw - itemsKrw) })}
                    </Txt>
                  ) : null}
                </View>
                <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
                  <Txt variant="caption" dim>{value}</Txt>
                  {on ? <Icon name="check" size={14} color={color.savings.text} /> : null}
                </View>
              </View>
            </Press>
          );
        })}
        <Txt variant="caption" dim>{t("promo.checkout.bestPicked")}</Txt>
        <Button label={t("promo.checkout.apply", { amount: formatKrw(applied) })} onPress={onClose} />
      </View>
    </GlassSheet>
  );
}
