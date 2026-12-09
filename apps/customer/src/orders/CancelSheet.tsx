import { Button, Chip, GlassSheet, Txt, color, formatKrw, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { cancelMyOrder, requestMyOrderCancel } from "../api/commerce";
import type { Order } from "../api/commerceTypes";
import { useT } from "../i18n";
import type { CancelMode } from "./status";

const REASONS = ["CHANGE_OF_MIND", "WRONG_OPTION", "FOUND_BETTER_PRICE", "OTHER"] as const;
type CancelReason = (typeof REASONS)[number];
type Outcome = { kind: "done"; order: Order } | { kind: "requested" };

/**
 * Cancel entry for a paid order. "instant" cancels and refunds now (C-46, before seller confirm).
 * "request" sends a cancel request the seller must approve before any refund (C-47).
 * onChanged hands the updated order back so the parent screen can refresh its status.
 */
export function CancelSheet({ visible, mode, order, token, onClose, onChanged }: {
  visible: boolean; mode: CancelMode; order: Order; token: string; onClose: () => void; onChanged: (order: Order) => void;
}) {
  const { t } = useT();
  const [reason, setReason] = useState<CancelReason>("CHANGE_OF_MIND");
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [outcome, setOutcome] = useState<Outcome | null>(null);
  // Null mode means the order was just cancelled instantly and the sheet stays open for the done notice.
  const isRequest = mode === "request";

  const confirm = async () => {
    setBusy(true);
    setFailed(false);
    try {
      if (!isRequest) {
        const result = await cancelMyOrder(token, order.id, reason);
        setOutcome({ kind: "done", order: result });
        onChanged(result);
      } else {
        const result = await requestMyOrderCancel(token, order.id, reason);
        setOutcome({ kind: "requested" });
        onChanged(result);
      }
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  const close = () => {
    setOutcome(null);
    setFailed(false);
    onClose();
  };

  return (
    <GlassSheet visible={visible} onClose={close}>
      {outcome?.kind === "done" ? <DoneNotice order={outcome.order} onDone={close} /> : null}
      {outcome?.kind === "requested" ? (
        <>
          <Txt variant="title">{t("c2.cancel.requestedTitle")}</Txt>
          <Txt variant="caption" dim>{t("c2.cancel.requestedBody")}</Txt>
          <Button label={t("c2.cancel.done")} onPress={close} />
        </>
      ) : null}
      {outcome === null ? (
        <>
          <Txt variant="title">{t(isRequest ? "c2.cancel.requestTitle" : "c2.cancel.title")}</Txt>
          <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
            {REASONS.map((r) => (
              <Chip key={r} label={t(`c2.cancel.reason.${r}`)} selected={reason === r} onPress={() => setReason(r)} />
            ))}
          </View>
<<<<<<< HEAD
          <Txt variant="caption" dim>{t("c2.cancel.refundLine", { amount: formatKrw(order.totalKrw) })}</Txt>
          <Txt variant="caption" dim>{t("c2.cancel.restoreNotice")}</Txt>
          {failed ? <Txt variant="caption" tone={color.danger}>{t("c2.cancel.error")}</Txt> : null}
          <Button label={t("c2.cancel.keep")} kind="glass" onPress={close} />
          <Button label={t("order.cancel")} busy={busy} onPress={() => void confirm()} />
=======
          <Txt variant="caption" dim>{t(isRequest ? "c2.cancel.requestLine" : "c2.cancel.refundLine", { amount: formatKrw(order.totalKrw) })}</Txt>
          {failed ? <Txt variant="caption" tone={color.danger}>{t("c2.cancel.error")}</Txt> : null}
          <Button label={t("c2.cancel.keep")} kind="glass" onPress={close} />
          <Button
            label={t(isRequest ? "c2.cancel.requestSubmit" : "order.cancel")}
            kind="danger"
            busy={busy}
            onPress={() => void confirm()}
          />
>>>>>>> origin/main
        </>
      ) : null}
    </GlassSheet>
  );
}

/** Cancel complete notice (c-cancel-done, C-46/C-51/C-59): time, KRW refund, approval no., timing, FX note, certificate. */
function DoneNotice({ order, onDone }: { order: Order; onDone: () => void }) {
  const { t } = useT();
  return (
    <>
      <Txt variant="title">{t("c2.cancel.doneTitle")}</Txt>
      <Txt variant="headline">{formatKrw(order.totalKrw)}</Txt>
      {order.cancelledAt ? (
        <Txt variant="caption" dim>{t("c2.cancel.cancelledAt", { time: new Date(order.cancelledAt).toLocaleString() })}</Txt>
      ) : null}
      <Txt variant="caption" dim>{t("c2.cancel.cancelNo", { orderNo: order.orderNo })}</Txt>
      {order.refundApprovalNo ? (
        <Txt variant="caption" dim>{t("c2.cancel.approvalNo", { approvalNo: order.refundApprovalNo })}</Txt>
      ) : null}
      <Txt variant="caption" dim>{t("c2.cancel.refundNotice")}</Txt>
      <Txt variant="caption" dim>{t("c2.cancel.fxNote")}</Txt>
      <Txt variant="caption" dim>{t("c2.cancel.certificate")}</Txt>
      <Button label={t("c2.cancel.done")} onPress={onDone} />
    </>
  );
}
