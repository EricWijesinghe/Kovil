import { Badge, Button, Empty, Failed, Field, GlassCard, listEntering, Screen, Txt, color, ListSkeleton } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import Animated, { useReducedMotion } from "react-native-reanimated";
import { decideSellerCancelRequest, listMySellerOrders, markSellerOrderPreparing, markSellerOrderShipped } from "../../../api/commerce";
import type { SellerOrder } from "../../../api/commerceTypes";
import { USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { canMarkPreparing, canMarkShipped, validateShipment, type ShipmentDraft } from "../../shipment";
import { useSession } from "../../../session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: SellerOrder[] };

/** Seller split orders: preparing, then shipped with carrier and tracking (FR-SEL-006). */
export default function SellerOrdersScreen() {
  const { t } = useT();
  const { token } = useSession();
  const reduced = useReducedMotion() ?? false;
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    if (USE_MOCK) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listMySellerOrders(token)
      .then((page) => setState({ status: "ready", items: page.items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("order.sellerOrders")}</Txt>
      {state.items.length === 0 ? <Empty icon="orders" text={t("order.sellerEmpty")} /> : null}
      {state.items.map((o, i) => (
        <Animated.View key={o.id} entering={listEntering(i, reduced)}>
          <SellerOrderCard order={o} onChanged={load} />
        </Animated.View>
      ))}
    </Screen>
  );
}

function SellerOrderCard({ order, onChanged }: { order: SellerOrder; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [draft, setDraft] = useState<ShipmentDraft>({ carrierCode: "", trackingNo: "" });
  const [errors, setErrors] = useState<Partial<Record<keyof ShipmentDraft, string>>>({});
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const run = async (action: () => Promise<unknown>) => {
    setBusy(true);
    setFailed(false);
    try {
      await action();
      onChanged();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  const ship = () => {
    const problems = validateShipment(draft);
    setErrors(problems);
    if (Object.keys(problems).length > 0 || !token) return;
    void run(() => markSellerOrderShipped(token, order.id, { carrierCode: draft.carrierCode.trim(), trackingNo: draft.trackingNo.trim() }));
  };

  return (
    <GlassCard>
      <Badge label={t(`order.sellerStatus.${order.status}`)} />
      {order.items.map((i) => <Txt key={i.id}>{i.productTitle} · {i.size} / {i.color} × {i.qty}</Txt>)}
      {order.cancelRequested ? (
        <>
          <Txt variant="caption" dim>{t("order.cancelRequest.sellerAsk")}</Txt>
          <Button label={t("order.cancelRequest.approve")} kind="danger" busy={busy} onPress={() => token && void run(() => decideSellerCancelRequest(token, order.id, true))} />
          <Button label={t("order.cancelRequest.decline")} kind="glass" busy={busy} onPress={() => token && void run(() => decideSellerCancelRequest(token, order.id, false))} />
        </>
      ) : null}
      {canMarkPreparing(order) ? (
        <Button label={t("order.markPreparing")} kind="glass" busy={busy} onPress={() => token && void run(() => markSellerOrderPreparing(token, order.id))} />
      ) : null}
      {canMarkShipped(order) ? (
        <>
          <Button label={t("barcode.title")} kind="glass" onPress={() => router.push({ pathname: "/(seller)/orders/scan", params: { orderId: order.id } })} />
          <Field label={t("order.carrier")} value={draft.carrierCode} autoCapitalize="none"
            error={errors.carrierCode ? t(errors.carrierCode) : undefined}
            onChangeText={(carrierCode) => setDraft({ ...draft, carrierCode })} />
          <Field label={t("order.trackingNo")} value={draft.trackingNo} autoCapitalize="characters"
            error={errors.trackingNo ? t(errors.trackingNo) : undefined}
            onChangeText={(trackingNo) => setDraft({ ...draft, trackingNo })} />
          <Button label={t("order.markShipped")} busy={busy} onPress={ship} />
        </>
      ) : null}
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("order.errorGeneric")}</Txt> : null}
    </GlassCard>
  );
}
