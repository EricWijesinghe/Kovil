import { Button, GlassCard, Screen, Txt, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { getMyOrder } from "../../../src/api/commerce";
import type { Order } from "../../../src/api/commerceTypes";
import { CertificateButton } from "../../../src/orders/CertificateButton";
import {
  HELP_AFTER_BUSINESS_DAYS,
  hasCancelCertificate,
  isHelpOpen,
  refundBusinessDays,
} from "../../../src/orders/refundModel";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

/** Refund not showing: approval number, certificate for the bank, help unlocks after 10 business days (c-refund-missing). */
export default function RefundMissingScreen() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const { token } = useSession();
  const [order, setOrder] = useState<Order | null>(null);

  useEffect(() => {
    if (token && id)
      void getMyOrder(token, id)
        .then(setOrder)
        .catch(() => setOrder(null));
  }, [token, id]);

  if (!order)
    return (
      <Screen>
        <Txt variant="caption" dim>
          {t("order.errorGeneric")}
        </Txt>
      </Screen>
    );
  const days = refundBusinessDays(order.cancelledAt, new Date());
  const helpOpen = isHelpOpen(days);
  const approval = order.refundApprovalNo ?? t("c2.cancel.approvalPendingShort");
  return (
    <Screen>
      <Txt variant="title">{t("order.refund.missingTitle")}</Txt>
      <Txt variant="caption" dim>
        {t("order.refund.missingSub", { orderNo: order.orderNo })}
      </Txt>
      <GlassCard>
        <Txt variant="bodyLg">{t("order.refund.stepWait")}</Txt>
        <Txt variant="caption" dim>
          {t("order.refund.stepWaitDays", {
            days: Math.min(days, HELP_AFTER_BUSINESS_DAYS),
            total: HELP_AFTER_BUSINESS_DAYS,
          })}
        </Txt>
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("order.refund.stepBank")}</Txt>
        <Txt variant="caption" dim>
          {t("order.refund.stepBankDetail", { orderNo: order.orderNo, amount: formatKrw(order.totalKrw) })}
        </Txt>
        <Txt variant="caption" dim>
          {t("c2.cancel.approvalNo", { approvalNo: approval })}
        </Txt>
        {hasCancelCertificate(order) ? <CertificateButton token={token} orderId={order.id} /> : null}
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("order.refund.stepHelp")}</Txt>
      </GlassCard>
      <Button
        label={t("order.refund.getHelp")}
        kind="primary"
        disabled={!helpOpen}
        onPress={() => router.push({ pathname: "/(shop)/support/new", params: { orderId: order.id } })}
      />
      {helpOpen ? null : (
        <Txt variant="caption" dim>
          {t("order.refund.helpLocked", { days: HELP_AFTER_BUSINESS_DAYS })}
        </Txt>
      )}
    </Screen>
  );
}
