import { Badge, Button, Failed, GlassCard, Loading, Screen, Txt, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { Fragment, useEffect, useState } from "react";
import { cancelMyOrder, getMyOrder } from "../../../src/api/commerce";
import type { Order } from "../../../src/api/commerceTypes";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { OrderTimeline } from "../../../src/shipping/OrderTimeline";
import { ReturnEntryButton } from "../../../src/returns/ReturnEntryButton";
import { ReviewEntryButton } from "../../../src/reviews/ReviewEntryButton";
import { canCancel, paidPhase, shipmentLabel } from "../../../src/orders/status";
import { PurchaseConfirmButton } from "../../../src/purchase/PurchaseConfirmButton";
import { ReceiptLinks } from "../../../src/purchase/ReceiptLinks";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; order: Order };

/** Order detail with per-seller split, shipment info and pre-shipment cancel (FR-CUS-016). */
export default function OrderDetailScreen() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  const [busy, setBusy] = useState(false);

  const load = () => {
    if (!token || !id) return;
    setState({ status: "loading" });
    getMyOrder(token, id)
      .then((order) => setState({ status: "ready", order }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, id]);

  const cancel = async (order: Order) => {
    if (!token) return;
    setBusy(true);
    try {
      setState({ status: "ready", order: await cancelMyOrder(token, order.id, "CHANGE_OF_MIND") });
    } catch {
      setState({ status: "error" });
    } finally {
      setBusy(false);
    }
  };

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
      {canCancel(order) ? (
        <Button label={t("order.cancel")} kind="danger" busy={busy} onPress={() => void cancel(order)} />
      ) : null}
      {order.status === "PAID" ? <ReturnEntryButton orderId={order.id} /> : null}
      <Button label={t("support.newTitle")} kind="glass" onPress={() => router.push({ pathname: "/(shop)/support/new", params: { orderId: order.id } })} />
      {order.sellers.some((s) => s.status === "DELIVERED") ? (
        <PurchaseConfirmButton token={token} orderId={order.id} onConfirmed={load} />
      ) : null}
      <ReceiptLinks token={token} orderId={order.id} />
      <GlassCard>
        <Txt variant="bodyLg">{t("notify.tracking.title")}</Txt>
        <OrderTimeline token={token} orderId={order.id} />
      </GlassCard>
    </Screen>
  );
}
