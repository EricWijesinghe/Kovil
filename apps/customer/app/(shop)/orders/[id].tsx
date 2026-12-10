import { Badge, Button, Failed, GlassCard, Loading, Screen, Txt, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { Fragment, useEffect, useState } from "react";
import { getMyOrder } from "../../../src/api/commerce";
import type { Order } from "../../../src/api/commerceTypes";
import { useT } from "../../../src/i18n";
import { CancelSheet } from "../../../src/orders/CancelSheet";
import { useSession } from "../../../src/session/SessionProvider";
import { OrderTimeline } from "../../../src/shipping/OrderTimeline";
import { ReturnEntryButton } from "../../../src/returns/ReturnEntryButton";
import { ReviewEntryButton } from "../../../src/reviews/ReviewEntryButton";
import { cancelMode, cancelRequestPending, canStartClaim, isShipDelayed, isSoldOut, paidPhase, shipmentLabel } from "../../../src/orders/status";
import { AskSellerButton } from "../../../src/orders/AskSellerButton";
import { ShipDelayNotice } from "../../../src/orders/ShipDelayNotice";
import { RefundDoneNotice } from "../../../src/orders/RefundDoneNotice";
import { SoldOutNotice } from "../../../src/orders/SoldOutNotice";
import { PurchaseConfirmButton } from "../../../src/purchase/PurchaseConfirmButton";
import { autoConfirmAt, formatDay, latestDeliveredAt } from "../../../src/orders/refundModel";
import { ReceiptLinks } from "../../../src/purchase/ReceiptLinks";

function firstProductId(order: Order): string | undefined {
  return order.sellers.flatMap((s) => s.items)[0]?.productId;
}

type State = { status: "loading" } | { status: "error" } | { status: "ready"; order: Order };

/** Order detail with per-seller split, shipment info and pre-shipment cancel (FR-CUS-016). */
export default function OrderDetailScreen() {
  const { t, locale } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  const [cancelOpen, setCancelOpen] = useState(false);

  const load = () => {
    if (!token || !id) return;
    setState({ status: "loading" });
    getMyOrder(token, id)
      .then((order) => setState({ status: "ready", order }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, id]);

  if (state.status === "loading")
    return (
      <Screen>
        <Loading />
      </Screen>
    );
  if (state.status === "error")
    return (
      <Screen>
        <Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} />
      </Screen>
    );
  const { order } = state;
  const phase = paidPhase(order);
  const deliveredAt = latestDeliveredAt(order);
  const mode = cancelMode(order);
  const requestPending = cancelRequestPending(order);
  return (
    <Screen>
      <Txt variant="title">{order.orderNo}</Txt>
      <Badge label={t(`order.status.${order.status}`)} />
      {phase ? (
        <GlassCard>
          <Txt variant="caption" dim>
            {t(phase === "paid" ? "orderState.paidHint" : "orderState.preparingHint")}
          </Txt>
        </GlassCard>
      ) : null}
      {order.sellers.map((s) => (
        <Fragment key={s.sellerId}>
          {isShipDelayed(s) ? <ShipDelayNotice token={token} sellerId={s.sellerId} onRequestCancel={() => setCancelOpen(true)} /> : null}
          <GlassCard>
          <Txt variant="caption" dim>{t(`order.sellerStatus.${s.status}`)}</Txt>
          {s.items.map((i) => (
            <Fragment key={i.id}>
              <Txt>{i.productTitle} · {i.size} / {i.color} × {i.qty} · {formatKrw(i.lineTotalKrw)}</Txt>
              {i.shipment ? <Txt variant="caption" dim>{t("order.tracking", { carrier: i.shipment.carrierCode, trackingNo: i.shipment.trackingNo })}</Txt> : null}
              <ReviewEntryButton token={token} productId={i.productId} />
            </Fragment>
          ))}
          <Txt variant="caption" dim>{shipmentLabel(s.shipment, t)}</Txt>
          {s.shipment ? (
            <>
              <Button label={t("order.track")} kind="glass" onPress={() => router.push({ pathname: "/(shop)/orders/tracking", params: { id: order.id } })} />
              <AskSellerButton token={token} sellerId={s.sellerId} />
            </>
          ) : null}
          </GlassCard>
        </Fragment>
      ))}
      <GlassCard strong>
        <Txt>
          {t("order.total")}: {formatKrw(order.totalKrw)}
        </Txt>
      </GlassCard>
      {isSoldOut(order) ? (
        <SoldOutNotice
          order={order}
          onRefundHelp={() =>
            router.push({ pathname: "/(shop)/orders/refund-missing", params: { id: order.id } })
          }
          onOpenProduct={(productId) => router.push(`/product/${productId}`)}
        />
      ) : null}
      {order.status === "REFUNDED" ? <RefundDoneNotice order={order} /> : null}
      {requestPending ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("c2.cancel.pendingHint")}</Txt>
        </GlassCard>
      ) : null}
      {mode && !requestPending ? (
        <Button label={t(mode === "request" ? "c2.cancel.requestEntry" : "order.cancel")} kind="danger" onPress={() => setCancelOpen(true)} />
      ) : null}
      {token && (mode || cancelOpen) ? (
        // Stays mounted after cancelling so the done or requested notice can show; mode is null once cancelled instantly.
        <CancelSheet
          visible={cancelOpen}
          mode={mode}
          order={order}
          token={token}
          onClose={() => setCancelOpen(false)}
          onChanged={(updated) => setState({ status: "ready", order: updated })}
        />
      ) : null}
      {canStartClaim(order) ? <ReturnEntryButton orderId={order.id} /> : null}
      <Button label={t("support.newTitle")} kind="glass" onPress={() => router.push({ pathname: "/(shop)/support/new", params: { orderId: order.id } })} />
      {!order.sellers.every((s) => s.status === "CONFIRMED" || s.status === "SETTLED") ? (
        <Button
          label={t("support.sellerSilent.action")}
          kind="glass"
          onPress={() => router.push({ pathname: "/(shop)/support/new", params: { orderId: order.id, category: "SELLER_NO_RESPONSE" } })}
        />
      ) : null}
      {order.sellers.some((s) => s.status === "DELIVERED") ? (
        <>
          {deliveredAt ? (
            <>
              <Txt variant="caption" dim>
                {t("order.delivered.on", { date: formatDay(deliveredAt, locale) })}
              </Txt>
              <Txt variant="caption" dim>
                {t("purchase.autoConfirmOn", { date: formatDay(autoConfirmAt(deliveredAt), locale) })}
              </Txt>
            </>
          ) : null}
          <PurchaseConfirmButton
            token={token}
            orderId={order.id}
            productId={firstProductId(order)}
            onConfirmed={load}
          />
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
