import { Badge, Button, Failed, GlassCard, Loading, Screen, Txt, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { Fragment, useEffect, useState } from "react";
import { getCancelRequest, getMyOrder } from "../../../src/api/commerce";
import type { CancelRequest, Order } from "../../../src/api/commerceTypes";
import { useT } from "../../../src/i18n";
import { CancelRequestStatus } from "../../../src/orders/CancelRequestStatus";
import { CancelSheet, type CancelMode } from "../../../src/orders/CancelSheet";
import { useSession } from "../../../src/session/SessionProvider";
import { OrderTimeline } from "../../../src/shipping/OrderTimeline";
import { ReturnEntryButton } from "../../../src/returns/ReturnEntryButton";
import { ReviewEntryButton } from "../../../src/reviews/ReviewEntryButton";
import { canCancel, canRequestCancel, canStartClaim, isSoldOut, paidPhase, shipmentLabel } from "../../../src/orders/status";
import { RefundDoneNotice } from "../../../src/orders/RefundDoneNotice";
import { SoldOutNotice } from "../../../src/orders/SoldOutNotice";
import { PurchaseConfirmButton } from "../../../src/purchase/PurchaseConfirmButton";
import { ReceiptLinks } from "../../../src/purchase/ReceiptLinks";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; order: Order };

/** Order detail with per-seller split, shipment info and pre-shipment cancel (FR-CUS-016). */
export default function OrderDetailScreen() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  const [cancelOpen, setCancelOpen] = useState(false);
  const [cancelMode, setCancelMode] = useState<CancelMode>("instant");
  const [cancelRequest, setCancelRequest] = useState<CancelRequest | null>(null);

  const refreshCancelRequest = () => {
    if (token && id) getCancelRequest(token, id).then(setCancelRequest).catch(() => setCancelRequest(null));
  };
  const load = () => {
    if (!token || !id) return;
    setState({ status: "loading" });
    getMyOrder(token, id)
      .then((order) => setState({ status: "ready", order }))
      .catch(() => setState({ status: "error" }));
    getCancelRequest(token, id).then(setCancelRequest).catch(() => setCancelRequest(null));
  };
  useEffect(load, [token, id]);

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  const { order } = state;
  const phase = paidPhase(order);
  return (
    <Screen>
      <Txt variant="title">{order.orderNo}</Txt>
      <Badge label={t(`order.status.${order.status}`)} />
      {phase ? (
        <GlassCard>
          <Txt variant="caption" dim>{t(phase === "paid" ? "orderState.paidHint" : "orderState.preparingHint")}</Txt>
        </GlassCard>
      ) : null}
      {order.sellers.map((s) => (
        <GlassCard key={s.sellerId}>
          <Txt variant="caption" dim>{t(`order.sellerStatus.${s.status}`)}</Txt>
          {s.items.map((i) => (
            <Fragment key={i.id}>
              <Txt>{i.productTitle} · {i.size} / {i.color} × {i.qty} · {formatKrw(i.lineTotalKrw)}</Txt>
              <ReviewEntryButton token={token} productId={i.productId} />
            </Fragment>
          ))}
          <Txt variant="caption" dim>{shipmentLabel(s.shipment, t)}</Txt>
        </GlassCard>
      ))}
      <GlassCard strong>
        <Txt>{t("order.total")}: {formatKrw(order.totalKrw)}</Txt>
      </GlassCard>
      {isSoldOut(order) ? (
        <SoldOutNotice order={order} onRefundHelp={() => router.push({ pathname: "/(shop)/orders/refund-missing", params: { id: order.id } })} />
      ) : null}
      {order.status === "REFUNDED" ? <RefundDoneNotice order={order} /> : null}
      {cancelRequest ? <CancelRequestStatus request={cancelRequest} /> : null}
      {canCancel(order) ? (
        <Button label={t("order.cancel")} kind="danger" onPress={() => { setCancelMode("instant"); setCancelOpen(true); }} />
      ) : null}
      {canRequestCancel(order) && cancelRequest?.status !== "REQUESTED" ? (
        <Button label={t("order.cancelRequest.button")} kind="danger" onPress={() => { setCancelMode("request"); setCancelOpen(true); }} />
      ) : null}
      {token && (canCancel(order) || canRequestCancel(order) || cancelOpen) ? (
        // Stays mounted after cancelling so the done notice can show; order is already CANCELLED by then.
        <CancelSheet
          visible={cancelOpen}
          mode={cancelMode}
          order={order}
          token={token}
          onClose={() => setCancelOpen(false)}
          onCancelled={(cancelled) => setState({ status: "ready", order: cancelled })}
          onRequested={refreshCancelRequest}
          onRefundHelp={() => router.push({ pathname: "/(shop)/orders/refund-missing", params: { id: order.id } })}
        />
      ) : null}
      {canStartClaim(order) ? <ReturnEntryButton orderId={order.id} /> : null}
      <Button label={t("support.newTitle")} kind="glass" onPress={() => router.push({ pathname: "/(shop)/support/new", params: { orderId: order.id } })} />
      {order.sellers.some((s) => s.status === "DELIVERED") ? (
        <>
          <Txt variant="caption" dim>{t("purchase.autoConfirmNotice")}</Txt>
          <PurchaseConfirmButton token={token} orderId={order.id} onConfirmed={load} />
        </>
      ) : null}
      <ReceiptLinks token={token} orderId={order.id} />
      <GlassCard>
        <Txt variant="bodyLg">{t("notify.tracking.title")}</Txt>
        <OrderTimeline token={token} orderId={order.id} />
      </GlassCard>
    </Screen>
  );
}
