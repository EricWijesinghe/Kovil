import { Glass, Icon, Press, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { View } from "react-native";
import type { WalletCoupon } from "../api/coupons";
import { useT } from "../i18n";
import { toggleCoupon } from "./couponMath";

/** Checkout coupon picker: one platform slot and one seller slot, toggled from the wallet. */
export function CouponApplyPanel({ coupons, selected, onChange }: {
  coupons: WalletCoupon[];
  selected: string[];
  onChange: (next: string[]) => void;
}) {
  const { t } = useT();
  return (
    <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }} accessibilityRole="radiogroup">
      <Txt variant="bodyLg">{t("promo.checkout.applyTitle")}</Txt>
      {coupons.length === 0 ? <Txt dim>{t("promo.checkout.none")}</Txt> : null}
      {coupons.map((c) => {
        const on = selected.includes(c.id);
        const slot = c.funding === "PLATFORM" ? t("promo.checkout.platformSlot") : t("promo.checkout.sellerSlot");
        return (
          <Press
            key={c.id}
            onPress={() => onChange(toggleCoupon(selected, c, coupons))}
            accessibilityRole="checkbox"
            accessibilityState={{ checked: on }}
            accessibilityLabel={`${c.name}, ${slot}`}
          >
            <View style={{ flexDirection: "row", justifyContent: "space-between", paddingVertical: space.xs }}>
              <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
                <Txt variant="body" style={{ color: on ? color.savings.text : undefined }}>{c.name}</Txt>
                {on ? <Icon name="check" size={14} color={color.savings.text} /> : null}
              </View>
              <Txt variant="caption" dim>{c.kind === "FIXED" ? formatKrw(c.valueKrw ?? 0) : `${c.percent ?? 0}%`}</Txt>
            </View>
            <Txt variant="caption" dim>{slot}</Txt>
          </Press>
        );
      })}
    </Glass>
  );
}
