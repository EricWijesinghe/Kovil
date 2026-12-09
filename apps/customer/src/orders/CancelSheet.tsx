import { Button, Chip, GlassSheet, Txt, color, formatKrw, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { cancelMyOrder, requestCancelMyOrder } from "../api/commerce";
import type { CancelRequest, Order } from "../api/commerceTypes";
import { useT } from "../i18n";
import { formatWhen } from "./status";

const REASONS = ["CHANGE_OF_MIND", "WRONG_OPTION", "FOUND_BETTER_PRICE", "OTHER"] as const;
type CancelReason = (typeof REASONS)[number];

/** instant: C-46 cancel before the seller confirms. request: C-47 ask the seller once preparing started. */
export type CancelMode = "instant" | "request";

interface Props {
  visible: boolean;
  mode: CancelMode;
  order: Order;
  token: string;
  onClose: () => void;
  /** Instant cancel succeeded: the order comes back CANCELLED so the parent can refresh. */
  onCancelled: (order: Order) => void;
  /** Request sent: the parent reloads the cancel request status. */
  onRequested: (request: CancelRequest) => void;
  onRefundHelp: () => void;
}

type Done = { kind: "instant"; order: Order } | { kind: "request" };

/** Cancel confirmation (C-46 instant, C-47 request) and the matching done notice with refund detail. */
export function CancelSheet({ visible, mode, order, token, onClose, onCancelled, onRequested, onRefundHelp }: Props) {
  const [reason, setReason] = useState<CancelReason>("CHANGE_OF_MIND");
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [done, setDone] = useState<Done | null>(null);

  const confirm = async () => {
    setBusy(true);
    setFailed(false);
    try {
      if (mode === "instant") {
        const cancelled = await cancelMyOrder(token, order.id, reason);
        setDone({ kind: "instant", order: cancelled });
        onCancelled(cancelled);
      } else {
        const request = await requestCancelMyOrder(token, order.id, reason);
        setDone({ kind: "request" });
        onRequested(request);
      }
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  const close = () => {
    setDone(null);
    setFailed(false);
    onClose();
  };

  return (
    <GlassSheet visible={visible} onClose={close}>
      {done?.kind === "instant" ? (
        <InstantDone order={done.order} onRefundHelp={() => { close(); onRefundHelp(); }} onClose={close} />
      ) : done?.kind === "request" ? (
        <RequestSent onClose={close} />
      ) : (
        <Form mode={mode} order={order} reason={reason} onReason={setReason} failed={failed} busy={busy} onConfirm={() => void confirm()} onKeep={close} />
      )}
    </GlassSheet>
  );
}

function Form({ mode, order, reason, onReason, failed, busy, onConfirm, onKeep }: {
  mode: CancelMode; order: Order; reason: CancelReason; onReason: (r: CancelReason) => void;
  failed: boolean; busy: boolean; onConfirm: () => void; onKeep: () => void;
}) {
  const { t } = useT();
  const instant = mode === "instant";
  return (
    <>
      <Txt variant="title">{t(instant ? "c2.cancel.title" : "c2.cancel.requestTitle")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {REASONS.map((r) => (
          <Chip key={r} label={t(`c2.cancel.reason.${r}`)} selected={reason === r} onPress={() => onReason(r)} />
        ))}
      </View>
      {instant ? (
        <>
          <Txt variant="caption" dim>{t("c2.cancel.refundLine", { amount: formatKrw(order.totalKrw) })}</Txt>
          {order.discountKrw > 0 ? <Txt variant="caption" dim>{t("c2.cancel.couponBack")}</Txt> : null}
        </>
      ) : (
        <Txt variant="caption" dim>{t("c2.cancel.requestBody")}</Txt>
      )}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("c2.cancel.error")}</Txt> : null}
      <Button label={t("c2.cancel.keep")} kind="glass" onPress={onKeep} />
      <Button label={t(instant ? "order.cancel" : "c2.cancel.requestSend")} kind="danger" busy={busy} onPress={onConfirm} />
    </>
  );
}

function InstantDone({ order, onRefundHelp, onClose }: { order: Order; onRefundHelp: () => void; onClose: () => void }) {
  const { t } = useT();
  return (
    <>
      <Txt variant="title">{t("c2.cancel.doneTitle")}</Txt>
      <Txt variant="headline">{t("c2.cancel.refundAmount", { amount: formatKrw(order.totalKrw) })}</Txt>
      <Txt variant="caption" dim>{t("c2.cancel.cancelledAt", { time: formatWhen(order.cancelledAt) })}</Txt>
      <Txt variant="caption" dim>{t("c2.cancel.cancelNo", { orderNo: order.orderNo })}</Txt>
      {order.discountKrw > 0 ? <Txt variant="caption" dim>{t("c2.cancel.couponBack")}</Txt> : null}
      <Txt variant="caption" dim>{t("c2.cancel.refundNotice")}</Txt>
      <Button label={t("c2.cancel.missingRefund")} kind="glass" onPress={onRefundHelp} />
      <Button label={t("c2.cancel.done")} onPress={onClose} />
    </>
  );
}

function RequestSent({ onClose }: { onClose: () => void }) {
  const { t } = useT();
  return (
    <>
      <Txt variant="title">{t("c2.cancel.requestSentTitle")}</Txt>
      <Txt variant="caption" dim>{t("c2.cancel.requestSentBody")}</Txt>
      <Button label={t("c2.cancel.done")} onPress={onClose} />
    </>
  );
}
