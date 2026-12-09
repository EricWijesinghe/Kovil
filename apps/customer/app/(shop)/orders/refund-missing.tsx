import { Button, GlassCard, Screen, Txt, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { Linking } from "react-native";
import { getMyOrder } from "../../../src/api/commerce";
import type { Order } from "../../../src/api/commerceTypes";
import { HELP_AFTER_BUSINESS_DAYS, refundHelpOpen, refundWaitDays, shortDate } from "../../../src/orders/refundTiming";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { statementUrl } from "../../../src/purchase/api";

/** Refund not showing, third-stage notice (c-refund-missing, C-51): wait, check with the bank using the cancel details, then get help after 10 business days. */
export default function RefundMissingScreen() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const { token } = useSession();
  const [order, setOrder] = useState<Order | null>(null);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    if (token && id) void getMyOrder(token, id).then(setOrder).catch(() => setFailed(true));
  }, [token, id]);

  if (failed) return <Screen><Txt variant="caption" dim>{t("order.errorGeneric")}</Txt></Screen>;
  if (!order) return <Screen><Txt variant="caption" dim>{t("c.loading")}</Txt></Screen>;
  // Cancelled orders carry cancelledAt; a legacy row without it counts from the order date.
  const since = order.cancelledAt ?? order.createdAt;
  const days = refundWaitDays(since, new Date());
  const helpOpen = refundHelpOpen(since, new Date());
  return (
    <Screen>
      <Txt variant="title">{t("order.refund.missingTitle")}</Txt>
      <Txt variant="caption" dim>{t("order.refund.missingSub", { orderNo: order.orderNo })}</Txt>
      <GlassCard>
        <Txt variant="bodyLg">{t("order.refund.stepWait")}</Txt>
        <Txt variant="caption" dim>{t("order.refund.stepWaitDays", { days: Math.min(days, HELP_AFTER_BUSINESS_DAYS), total: HELP_AFTER_BUSINESS_DAYS })}</Txt>
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("order.refund.stepBank")}</Txt>
        <Txt variant="caption" dim>
          {t("order.refund.bankDetail", { orderNo: order.orderNo, amount: formatKrw(order.totalKrw), date: shortDate(since) })}
        </Txt>
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("order.refund.stepHelp")}</Txt>
      </GlassCard>
      <Button label={t("order.refund.receipt")} kind="glass" onPress={() => void Linking.openURL(statementUrl(order.id))} />
      <Button
        label={t("order.refund.getHelp")}
        kind="primary"
        disabled={!helpOpen}
        onPress={() => router.push({ pathname: "/(shop)/support/new", params: { orderId: order.id } })}
      />
      {helpOpen ? null : <Txt variant="caption" dim>{t("order.refund.helpLocked", { days: HELP_AFTER_BUSINESS_DAYS })}</Txt>}
    </Screen>
  );
}
