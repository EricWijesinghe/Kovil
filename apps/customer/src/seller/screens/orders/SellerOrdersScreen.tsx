import { Badge, Button, Chip, Empty, Failed, Field, GlassCard, listEntering, ListSkeleton, Screen, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import Animated, { useReducedMotion } from "react-native-reanimated";
import { importSellerShipments, listMySellerOrders, markSellerOrderPreparing, markSellerOrderShipped, markSellerOrderSoldOut } from "../../../api/commerce";
import type { SellerOrder, ShipmentImportRow } from "../../../api/commerceTypes";
import { DEMO, USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useSellerStrings } from "../../sellerStrings";
import { canMarkPreparing, canMarkShipped, deadlineState, validateShipment, type ShipmentDraft } from "../../shipment";
import { DEFAULT_SOLD_OUT_REASON, SOLD_OUT_REASONS, canMarkSoldOut, type SoldOutReason } from "../../orderActions";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: SellerOrder[] };
type Run = (action: () => Promise<unknown>) => void;

/** Seller split orders: confirm, sold-out cancel, then shipping (FR-SEL-006, S-23); cancel requests have their own screen (S-24). */
export function SellerOrdersScreen() {
  const { t } = useT();
  const { token } = useSession();
  const reduced = useReducedMotion() ?? false;
  const [state, setState] = useState<State>({ status: "loading" });
  const strings = useSellerStrings();

  const load = () => {
    if (!token) return;
    // Demo serves seller fixtures through the API client; only the non-demo mock stays empty.
    if (USE_MOCK && !DEMO) {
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
  const items = state.items;
  return (
    <Screen>
      <Txt variant="title">{t("order.sellerOrders")}</Txt>
      <BulkShipImport onDone={load} />
      <Button label={t("sellerCancel.open")} kind="glass" onPress={() => router.push("/(seller)/orders/cancel-requests")} />
      {items.length === 0 ? <Empty icon="orders" text={t("order.sellerEmpty")} /> : null}
      {items.map((o, i) => (
        <Animated.View key={o.id} entering={listEntering(i, reduced)}>
          <SellerOrderCard order={o} onChanged={load} />
        </Animated.View>
      ))}
    </Screen>
  );
}

/** Courier CSV paste: one row per seller group (sellerOrderId,carrierCode,trackingNo). Each row saves or is refused alone. */
function BulkShipImport({ onDone }: { onDone: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [csv, setCsv] = useState("");
  const [rows, setRows] = useState<ShipmentImportRow[] | null>(null);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const submit = async () => {
    if (!token || csv.trim() === "") return;
    setBusy(true);
    setFailed(false);
    try {
      const result = await importSellerShipments(token, csv);
      setRows(result.rows);
      if (result.rows.some((r) => r.saved)) onDone();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <GlassCard>
      <Txt variant="headline">{t("order.bulkTitle")}</Txt>
      <Txt variant="caption" dim>{t("order.bulkHelp")}</Txt>
      <Field label={t("order.bulkCsv")} value={csv} multiline autoCapitalize="none" onChangeText={setCsv} />
      <Button label={t("order.bulkSubmit")} kind="glass" busy={busy} onPress={submit} />
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("order.errorGeneric")}</Txt> : null}
      {rows?.map((r) => (
        <Txt key={r.row} variant="caption" tone={r.saved ? undefined : color.danger}>
          {r.saved
            ? t("order.bulkSaved", { row: r.row, orderId: r.sellerOrderId ?? "" })
            : t("order.bulkRefused", { row: r.row, reason: r.reason ?? "" })}
        </Txt>
      ))}
    </GlassCard>
  );
}

function DeadlineBadge({ shipDueAt }: { shipDueAt: string | null }) {
  const { t } = useT();
  const state = deadlineState(shipDueAt, Date.now());
  if (state === null) return null;
  return <Badge label={t(state === "overdue" ? "order.deadlineOverdue" : "order.deadlineSoon")} />;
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
      <DeadlineBadge shipDueAt={order.shipDueAt ?? null} />
      {order.items.map((i) => <Txt key={i.id}>{i.productTitle} · {i.size} / {i.color} × {i.qty}</Txt>)}
      {canMarkPreparing(order) ? (
        <Button label={t("order.markPreparing")} kind="glass" busy={busy} onPress={() => token && run(() => markSellerOrderPreparing(token, order.id))} />
      ) : null}
      {canMarkSoldOut(order) && token ? <SoldOutPanel busy={busy} run={run} onSoldOut={(reason) => markSellerOrderSoldOut(token, order.id, reason)} /> : null}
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
