import { Button, GlassCard, Txt, formatKrw } from "@kovil/ui";
import { router } from "expo-router";
import type { Order } from "../api/commerceTypes";
import { useT } from "../i18n";
import { YouMayAlsoLike } from "../components/YouMayAlsoLike";

/** Sold-out cancel: full refund already started, coupon and points returned, similar items in stock (c-order-soldout). */
export function SoldOutNotice({ order, onRefundHelp }: { order: Order; onRefundHelp: () => void }) {
  const { t, locale } = useT();
  const soldItem = order.sellers.flatMap((s) => s.items)[0];
  return (
    <>
      <GlassCard strong>
        <Txt variant="bodyLg">{t("order.soldOut.title")}</Txt>
        <Txt variant="caption" dim>{t("order.soldOut.body")}</Txt>
        <Txt>{t("order.soldOut.refunded", { amount: formatKrw(order.totalKrw) })}</Txt>
        <Txt variant="caption" dim>{t("order.soldOut.cancelNo", { orderNo: order.orderNo })}</Txt>
        {order.discountKrw > 0 ? <Txt variant="caption" dim>{t("order.soldOut.restored")}</Txt> : null}
        <Txt variant="caption" dim>{t("order.soldOut.eta")}</Txt>
        <Button label={t("order.refund.missingLink")} kind="glass" onPress={onRefundHelp} />
      </GlassCard>
      {soldItem ? (
        <YouMayAlsoLike
          productId={soldItem.productId}
          locale={locale}
          titleKey="order.soldOut.similar"
          onOpen={(id) => router.push(`/(shop)/product/${id}` as never)}
        />
      ) : null}
    </>
  );
}
