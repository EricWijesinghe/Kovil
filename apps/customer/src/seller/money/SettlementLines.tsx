import { Badge, Empty, GlassCard, Txt, color, formatKrw, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { SettlementLine } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { isoDate } from "./logic";
import { rateLabel, remainingPayable } from "./settlementLogic";

const TONE: Record<SettlementLine["status"], string> = {
  PENDING: color.text,
  RELEASED: color.success,
  REVERSED: color.danger,
};

/** Per-order split: sale, commission and PG fee at the rate stored on the order, then the seller amount. */
export function SettlementLines({ lines }: { lines: SettlementLine[] }) {
  const { t } = useT();
  if (lines.length === 0) return <Empty text={t("sellerSettlement.empty")} />;
  const scheduleOf = (l: SettlementLine) => {
    if (l.releasedAt) return t("sellerSettlement.lines.releasedOn", { date: isoDate(l.releasedAt) });
    if (l.releaseAt) return t("sellerSettlement.lines.releaseOn", { date: isoDate(l.releaseAt) });
    return isoDate(l.createdAt);
  };
  return (
    <GlassCard>
      <Txt variant="bodyLg" style={styles.heading}>{t("sellerSettlement.lines.title")}</Txt>
      {lines.map((l) => (
        <View key={l.sellerOrderId} style={styles.row} accessibilityLabel={`${l.orderId} ${formatKrw(remainingPayable(l))} ${t(`sellerSettlement.status.${l.status}`)}`}>
          <View style={styles.meta}>
            <Txt>{l.orderId}</Txt>
            <Txt variant="caption" dim>{scheduleOf(l)}</Txt>
            {l.paymentMethod ? <Txt variant="caption" dim>{t(`sellerSettlement.method.${l.paymentMethod}`)}</Txt> : null}
            <Txt variant="caption" dim>{`${t("sellerSettlement.lines.sale")} ${formatKrw(l.grossKrw)}`}</Txt>
            <Txt variant="caption" dim>{`${t("sellerSettlement.lines.commission")} −${formatKrw(l.commissionKrw)} (${rateLabel(l.commissionRateBp)})`}</Txt>
            <Txt variant="caption" dim>{`${t("sellerSettlement.lines.pgFee")} −${formatKrw(l.pgFeeKrw)} (${rateLabel(l.pgFeeRateBp)})`}</Txt>
            <Txt variant="caption" dim accessibilityHint={t("sellerCoupons.settlement.tooltip")}>{`${t("sellerCoupons.settlement.column")} −${formatKrw(l.sellerCouponDiscountKrw)}`}</Txt>
          </View>
          <View style={styles.amount}>
            <Txt>{formatKrw(remainingPayable(l))}</Txt>
            <Badge label={t(`sellerSettlement.status.${l.status}`)} tone={TONE[l.status]} />
          </View>
        </View>
      ))}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  heading: { fontWeight: "700", marginBottom: space.sm },
  row: { flexDirection: "row", alignItems: "flex-start", justifyContent: "space-between", paddingVertical: space.sm, gap: space.md },
  meta: { gap: space.xs, flex: 1 },
  amount: { alignItems: "flex-end", gap: space.xs },
});
