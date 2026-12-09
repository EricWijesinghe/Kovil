import { Button, Chip, GlassSheet, Txt, color, formatKrw, space } from "@kovil/ui";
import { useState } from "react";
import { Linking, View } from "react-native";
import { cancelMyOrder } from "../api/commerce";
import type { Order } from "../api/commerceTypes";
import { useT } from "../i18n";
import { statementUrl } from "../purchase/api";

const REASONS = ["CHANGE_OF_MIND", "WRONG_OPTION", "FOUND_BETTER_PRICE", "OTHER"] as const;
type CancelReason = (typeof REASONS)[number];

/**
 * Instant cancel for a paid order before shipment (C-46). Confirm with a reason, then the overseas-card refund notice (C-51, C-59):
 * cancel time, KRW amount, cancel no., receipt, and the path to "Don't see the refund?" (refund-missing).
 * onCancelled hands the cancelled order back so the parent screen can refresh its status.
 */
export function CancelSheet({ visible, order, token, onClose, onCancelled, onRefundHelp }: {
  visible: boolean; order: Order; token: string; onClose: () => void; onCancelled: (order: Order) => void; onRefundHelp: () => void;
}) {
  const { t } = useT();
  const [reason, setReason] = useState<CancelReason>("CHANGE_OF_MIND");
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [cancelled, setCancelled] = useState<Order | null>(null);

  const confirm = async () => {
    setBusy(true);
    setFailed(false);
    try {
      const result = await cancelMyOrder(token, order.id, reason);
      setCancelled(result);
      onCancelled(result);
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  const close = () => {
    setCancelled(null);
    setFailed(false);
    onClose();
  };

  return (
    <GlassSheet visible={visible} onClose={close}>
      {cancelled ? (
        <>
          <Txt variant="title">{t("c2.cancel.doneTitle")}</Txt>
          <Txt variant="headline">{formatKrw(cancelled.totalKrw)}</Txt>
          {cancelled.cancelledAt ? (
            <Txt variant="caption" dim>{t("c2.cancel.cancelledAt", { time: new Date(cancelled.cancelledAt).toLocaleString() })}</Txt>
          ) : null}
          <Txt variant="caption" dim>{t("c2.cancel.cancelNo", { orderNo: cancelled.orderNo })}</Txt>
          <Txt variant="caption" dim>{t("c2.cancel.refundNotice")}</Txt>
          <Button label={t("order.refund.receipt")} kind="glass" onPress={() => void Linking.openURL(statementUrl(cancelled.id))} />
          <Button label={t("order.refund.missingLink")} kind="glass" onPress={() => { close(); onRefundHelp(); }} />
          <Button label={t("c2.cancel.done")} onPress={close} />
        </>
      ) : (
        <>
          <Txt variant="title">{t("c2.cancel.title")}</Txt>
          <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
            {REASONS.map((r) => (
              <Chip key={r} label={t(`c2.cancel.reason.${r}`)} selected={reason === r} onPress={() => setReason(r)} />
            ))}
          </View>
          <Txt variant="caption" dim>{t("c2.cancel.refundLine", { amount: formatKrw(order.totalKrw) })}</Txt>
          {failed ? <Txt variant="caption" tone={color.danger}>{t("c2.cancel.error")}</Txt> : null}
          <Button label={t("c2.cancel.keep")} kind="glass" onPress={close} />
          <Button label={t("order.cancel")} kind="danger" busy={busy} onPress={() => void confirm()} />
        </>
      )}
    </GlassSheet>
  );
}
