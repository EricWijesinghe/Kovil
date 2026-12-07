import { Badge, Button, Empty, Failed, Field, GlassCard, Loading, Screen, Txt, color } from "@kovil/ui";
import { useEffect, useState } from "react";
import { listMySellerOrders, markSellerOrderPreparing, markSellerOrderShipped } from "../../../src/api/commerce";
import type { SellerOrder } from "../../../src/api/commerceTypes";
import { USE_MOCK } from "../../../src/api/config";
import { useT } from "../../../src/i18n";
import { canMarkPreparing, canMarkShipped, validateShipment, type ShipmentDraft } from "../../../src/seller/shipment";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: SellerOrder[] };

/** Seller split orders: preparing, then shipped with carrier and tracking (FR-SEL-006). */
export default function SellerOrdersScreen() {
  const { t } = useT();
  const { token } = useSession();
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

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("order.sellerOrders")}</Txt>
      {state.items.length === 0 ? <Empty text={t("order.sellerEmpty")} /> : null}
      {state.items.map((o) => (
        <SellerOrderCard key={o.id} order={o} onChanged={load} />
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
      {canMarkPreparing(order) ? (
        <Button label={t("order.markPreparing")} kind="glass" busy={busy} onPress={() => token && void run(() => markSellerOrderPreparing(token, order.id))} />
      ) : null}
      {canMarkShipped(order) ? (
        <>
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
