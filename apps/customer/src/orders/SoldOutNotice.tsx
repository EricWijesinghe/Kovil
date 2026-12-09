import { Button, GlassCard, Icon, Txt, color, formatKrw } from "@kovil/ui";
import { Linking, StyleSheet, View } from "react-native";
import type { Order } from "../api/commerceTypes";
import { useT } from "../i18n";
import { statementUrl } from "../purchase/api";

/** Sold-out cancel: full refund already started, coupon and points returned (c-order-soldout). */
export function SoldOutNotice({ order, onRefundHelp }: { order: Order; onRefundHelp: () => void }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <View style={styles.head}>
        <Icon name="bag" size={24} color={color.text} />
        <View style={styles.headText}>
          <Txt variant="bodyLg">{t("order.soldOut.title")}</Txt>
          <Txt variant="caption" dim>{t("order.soldOut.body")}</Txt>
        </View>
      </View>
      <Txt>{t("order.soldOut.refunded", { amount: formatKrw(order.totalKrw) })}</Txt>
      <Txt variant="caption" dim>{t("order.soldOut.cancelNo", { orderNo: order.orderNo })}</Txt>
      <Txt variant="caption" dim>{t("order.soldOut.restored")}</Txt>
      <Txt variant="caption" dim>{t("order.soldOut.eta")}</Txt>
      <Button label={t("order.refund.receipt")} kind="glass" onPress={() => void Linking.openURL(statementUrl(order.id))} />
      <Button label={t("order.refund.missingLink")} kind="glass" onPress={onRefundHelp} />
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  head: { flexDirection: "row", alignItems: "center", gap: 12 },
  headText: { flex: 1, gap: 2 },
});
