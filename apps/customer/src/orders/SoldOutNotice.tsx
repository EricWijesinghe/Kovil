import { Button, GlassCard, Icon, Txt, color, formatKrw } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { Order } from "../api/commerceTypes";
import { YouMayAlsoLike } from "../components/YouMayAlsoLike";
import { useT } from "../i18n";

/** Coupon window given back on a sold-out cancel. Mirrors PromoService.SOLD_OUT_COUPON_EXTENSION (7 days). */
export const SOLD_OUT_COUPON_EXTENSION_DAYS = 7;

/** Sold-out cancel: full refund already started, coupon and points returned, similar items (c-order-soldout). */
export function SoldOutNotice({
  order,
  onRefundHelp,
  onOpenProduct,
}: {
  order: Order;
  onRefundHelp: () => void;
  onOpenProduct: (productId: string) => void;
}) {
  const { t, locale } = useT();
  const productId = order.sellers.flatMap((s) => s.items)[0]?.productId;
  return (
    <GlassCard strong>
      <View style={styles.head}>
        <Icon name="bag" size={24} color={color.text} />
        <View style={styles.headText}>
          <Txt variant="bodyLg">{t("order.soldOut.title")}</Txt>
          <Txt variant="caption" dim>
            {t("order.soldOut.body")}
          </Txt>
        </View>
      </View>
      <Txt>{t("order.soldOut.refunded", { amount: formatKrw(order.totalKrw) })}</Txt>
      <Txt variant="caption" dim>
        {t("order.soldOut.cancelNo", { orderNo: order.orderNo })}
      </Txt>
      <Txt variant="caption" dim>
        {t("order.soldOut.couponExtension", { days: SOLD_OUT_COUPON_EXTENSION_DAYS })}
      </Txt>
      <Txt variant="caption" dim>
        {t("order.soldOut.pointsRestored")}
      </Txt>
      <Txt variant="caption" dim>
        {t("order.soldOut.eta")}
      </Txt>
      <Button label={t("order.refund.missingLink")} kind="glass" onPress={onRefundHelp} />
      {productId ? (
        <YouMayAlsoLike
          productId={productId}
          locale={locale}
          title={t("order.soldOut.similar")}
          onOpen={onOpenProduct}
        />
      ) : null}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  head: { flexDirection: "row", alignItems: "center", gap: 12 },
  headText: { flex: 1, gap: 2 },
});
