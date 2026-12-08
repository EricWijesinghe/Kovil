import { Glass, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { View } from "react-native";
import type { CartSeller } from "../api/commerceTypes";
import { useT } from "../i18n";
import { checkoutShipping } from "./checkoutMath";
import { SellerIdentityBlocks } from "./SellerIdentityBlocks";

/** One checkout block per seller group: identity, its lines, and the fee that seller's group pays. */
export function SellerCheckoutBlock({ seller }: { seller: CartSeller }) {
  const { t } = useT();
  const fee = checkoutShipping([seller]);
  return (
    <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }}>
      <SellerIdentityBlocks sellers={[seller]} />
      {seller.items.map((item) => (
        <View key={item.skuId} style={{ flexDirection: "row", justifyContent: "space-between", gap: space.sm }}>
          <Txt variant="body" style={{ flex: 1 }}>{`${item.productTitle} · ${item.size} / ${item.color} × ${item.qty}`}</Txt>
          <Txt variant="body">{formatKrw(item.lineTotalKrw)}</Txt>
        </View>
      ))}
      <View style={{ flexDirection: "row", justifyContent: "space-between" }}>
        <Txt variant="caption" dim>{t("checkout.seller.shipping")}</Txt>
        <Txt variant="caption" tone={fee === 0 ? color.savings.text : undefined}>
          {fee === 0 ? t("shop.freeShipping") : formatKrw(fee)}
        </Txt>
      </View>
    </Glass>
  );
}
