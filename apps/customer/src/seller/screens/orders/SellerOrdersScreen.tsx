import { Badge, Button, Chip, Empty, Failed, Field, GlassCard, listEntering, ListSkeleton, Screen, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import Animated, { useReducedMotion } from "react-native-reanimated";
import {
  approveSellerOrderCancelRequest,
  listMySellerOrders,
  markSellerOrderPreparing,
  markSellerOrderShipped,
  markSellerOrderSoldOut,
  rejectSellerOrderCancelRequest,
} from "../../../api/commerce";
import type { SellerOrder } from "../../../api/commerceTypes";
import { USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useSellerStrings } from "../../sellerStrings";
import { canMarkPreparing, canMarkShipped, validateShipment, type ShipmentDraft } from "../../shipment";
import {
  DEFAULT_SOLD_OUT_REASON,
  SOLD_OUT_REASONS,
  canApproveCancelRequest,
  canMarkSoldOut,
  canRejectCancelRequest,
  hasCancelRequest,
  trackingMatches,
  type SoldOutReason,
} from "../../orderActions";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: SellerOrder[] };
type Run = (action: () => Promise<unknown>) => void;

/** Seller split orders: confirm, sold-out cancel, buyer cancel requests, then shipping (FR-SEL-006, S-23, S-24). */
export function SellerOrdersScreen({ cancelRequestsOnly = false }: { cancelRequestsOnly?: boolean }) {
  const { t } = useT();
  const { token } = useSession();
  const reduced = useReducedMotion() ?? false;
  const [state, setState] = useState<State>({ status: "loading" });
  const strings = useSellerStrings();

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

  if (state.status === "loading" || !strings) return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  const items = cancelRequestsOnly ? state.items.filter(hasCancelRequest) : state.items;
  return (
    <Screen>
      <Txt variant="title">{cancelRequestsOnly ? t("sellerCancel.title") : t("order.sellerOrders")}</Txt>
      {!cancelRequestsOnly ? <Button label={t("sellerCancel.open")} kind="glass" onPress={() => router.push("/(seller)/orders/cancel-requests")} /> : null}
      {items.length === 0 ? <Empty icon="orders" text={cancelRequestsOnly ? t("sellerCancel.empty") : t("order.sellerEmpty")} /> : null}
      {items.map((o, i) => (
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

  const run: Run = (action) => {
    setBusy(true);
    setFailed(false);
    action()
      .then(onChanged)
      .catch(() => setFailed(true))
      .finally(() => setBusy(false));
  };

  const ship = () => {
    const problems = validateShipment(draft);
    setErrors(problems);
    if (Object.keys(problems).length > 0 || !token) return;
    run(() => markSellerOrderShipped(token, order.id, { carrierCode: draft.carrierCode.trim(), trackingNo: draft.trackingNo.trim() }));
  };

  return (
    <GlassCard>
      <Badge label={t(`order.sellerStatus.${order.status}`)} />
      {hasCancelRequest(order) ? <Badge label={t("sellerCancel.requested")} /> : null}
      {order.items.map((i) => <Txt key={i.id}>{i.productTitle} · {i.size} / {i.color} × {i.qty}</Txt>)}
      {canMarkPreparing(order) ? (
        <Button label={t("order.markPreparing")} kind="glass" busy={busy} onPress={() => token && run(() => markSellerOrderPreparing(token, order.id))} />
      ) : null}
      {canMarkSoldOut(order) && token ? <SoldOutPanel busy={busy} run={run} onSoldOut={(reason) => markSellerOrderSoldOut(token, order.id, reason)} /> : null}
      {canApproveCancelRequest(order) && token ? (
        <Button label={t("sellerCancel.approve")} busy={busy} onPress={() => run(() => approveSellerOrderCancelRequest(token, order.id))} />
      ) : null}
      {canRejectCancelRequest(order) && token ? (
        <CancelRejectPanel order={order} busy={busy} onReject={(trackingNo) => run(() => rejectSellerOrderCancelRequest(token, order.id, trackingNo))} />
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

/** Sold-out cancel: pick a reason, then the buyer is refunded in full at once (S-23). */
function SoldOutPanel({ busy, run, onSoldOut }: { busy: boolean; run: Run; onSoldOut: (reason: SoldOutReason) => Promise<unknown> }) {
  const { t } = useT();
  const [reason, setReason] = useState<SoldOutReason>(DEFAULT_SOLD_OUT_REASON);
  return (
    <>
      <Txt variant="caption">{t("sellerSoldOut.notice")}</Txt>
      {SOLD_OUT_REASONS.map((r) => (
        <Chip key={r} label={t(`sellerSoldOut.reason.${r}`)} selected={reason === r} onPress={() => setReason(r)} />
      ))}
      <Button label={t("sellerSoldOut.confirm")} busy={busy} onPress={() => run(() => onSoldOut(reason))} />
    </>
  );
}

/** Reject a buyer cancel request: only after shipment, typing the tracking number on record (S-24). */
function CancelRejectPanel({ order, busy, onReject }: { order: SellerOrder; busy: boolean; onReject: (trackingNo: string) => void }) {
  const { t } = useT();
  const [typed, setTyped] = useState("");
  const [error, setError] = useState<string | null>(null);
  const reject = () => {
    if (!trackingMatches(typed, order)) {
      setError("sellerCancel.errorTracking");
      return;
    }
    setError(null);
    onReject(typed.trim());
  };
  return (
    <>
      <Txt variant="caption">{t("sellerCancel.rejectHelp")}</Txt>
      <Field label={t("order.trackingNo")} value={typed} autoCapitalize="characters" error={error ? t(error) : undefined}
        onChangeText={setTyped} />
      <Button label={t("sellerCancel.reject")} kind="glass" busy={busy} onPress={reject} />
    </>
  );
}
