import { Badge, Button, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { markSellerOrderItemShipped, markSellerOrderPreparing, markSellerOrderShipped } from "../../api/commerce";
import type { OrderItem, SellerOrder } from "../../api/commerceTypes";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { canMarkItemShipped, canMarkPreparing, deadlineState, validateShipment, type ShipmentDraft } from "../shipment";
import { deadlineCounts } from "./logic";
import { useSellerAction } from "../useSellerAction";

const EMPTY_DRAFT: ShipmentDraft = { carrierCode: "", trackingNo: "" };

/** Orders to ship. One tap marks PAID orders as preparing; shipping needs carrier and tracking inline. */
export function ShipQueue({ orders, onChanged }: { orders: SellerOrder[]; onChanged: () => void }) {
  const { t } = useT();
  if (orders.length === 0) return <Txt variant="caption" dim>{t("sellerDash.ship.empty")}</Txt>;
  const counts = deadlineCounts(orders, Date.now());
  return (
    <View style={styles.list}>
      {counts.soon + counts.overdue > 0 ? (
        <Txt variant="caption" tone={counts.overdue > 0 ? color.danger : undefined}>
          {t("sellerDash.ship.deadlineSummary", counts)}
        </Txt>
      ) : null}
      {orders.map((o) => (
        <ShipRow key={o.id} order={o} onChanged={onChanged} />
      ))}
    </View>
  );
}

function ShipRow({ order, onChanged }: { order: SellerOrder; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [draft, setDraft] = useState<ShipmentDraft>(EMPTY_DRAFT);
  const [errors, setErrors] = useState<Partial<Record<keyof ShipmentDraft, string>>>({});
  const { busy, failed, run } = useSellerAction(onChanged);

  const prepare = () => {
    if (token) void run(() => markSellerOrderPreparing(token, order.id));
  };
  const ship = () => {
    const found = validateShipment(draft);
    setErrors(found);
    if (!token || Object.keys(found).length > 0) return;
    void run(() => markSellerOrderShipped(token, order.id, { carrierCode: draft.carrierCode.trim(), trackingNo: draft.trackingNo.trim() }));
  };

  const deadline = deadlineState(order.shipDueAt ?? null, Date.now());
  return (
    <GlassCard>
      <Txt variant="bodyLg">{`${t("sellerDash.ship.order")} ${order.id.slice(0, 8)}`}</Txt>
      <Badge label={order.status} />
      {deadline !== null ? <Badge label={t(deadline === "overdue" ? "order.deadlineOverdue" : "order.deadlineSoon")} /> : null}
      {canMarkPreparing(order) ? (
        <Button label={t("sellerDash.ship.prepare")} kind="glass" icon="cube-outline" busy={busy} onPress={prepare} />
      ) : null}
      <Field label={t("sellerDash.ship.carrier")} value={draft.carrierCode} error={errors.carrierCode ? t(errors.carrierCode) : undefined}
        onChangeText={(carrierCode) => setDraft({ ...draft, carrierCode })} autoCapitalize="none" />
      <Field label={t("sellerDash.ship.tracking")} value={draft.trackingNo} error={errors.trackingNo ? t(errors.trackingNo) : undefined}
        onChangeText={(trackingNo) => setDraft({ ...draft, trackingNo })} autoCapitalize="characters" />
      <Button label={t("sellerDash.ship.ship")} icon="send-outline" busy={busy} onPress={ship} />
      {failed ? <Txt variant="caption" tone={color.danger}>{t("sellerDash.ship.failed")}</Txt> : null}
      {order.items.filter((i) => canMarkItemShipped(order, i)).map((i) => (
        <ItemShipRow key={i.id} orderId={order.id} item={i} onChanged={onChanged} />
      ))}
    </GlassCard>
  );
}

/** One line on its own waybill, for orders whose items leave in separate parcels. */
function ItemShipRow({ orderId, item, onChanged }: { orderId: string; item: OrderItem; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [draft, setDraft] = useState<ShipmentDraft>(EMPTY_DRAFT);
  const [errors, setErrors] = useState<Partial<Record<keyof ShipmentDraft, string>>>({});
  const { busy, failed, run } = useSellerAction(onChanged);

  const ship = () => {
    const found = validateShipment(draft);
    setErrors(found);
    if (!token || Object.keys(found).length > 0) return;
    void run(() => markSellerOrderItemShipped(token, orderId, item.id, { carrierCode: draft.carrierCode.trim(), trackingNo: draft.trackingNo.trim() }));
  };

  return (
    <View style={styles.item}>
      <Txt variant="caption">{item.productTitle} · {item.size} / {item.color} × {item.qty}</Txt>
      <Field label={t("sellerDash.ship.carrier")} value={draft.carrierCode} error={errors.carrierCode ? t(errors.carrierCode) : undefined}
        onChangeText={(carrierCode) => setDraft({ ...draft, carrierCode })} autoCapitalize="none" />
      <Field label={t("sellerDash.ship.tracking")} value={draft.trackingNo} error={errors.trackingNo ? t(errors.trackingNo) : undefined}
        onChangeText={(trackingNo) => setDraft({ ...draft, trackingNo })} autoCapitalize="characters" />
      <Button label={t("sellerDash.ship.ship")} icon="send-outline" busy={busy} onPress={ship} />
      {failed ? <Txt variant="caption" tone={color.danger}>{t("sellerDash.ship.failed")}</Txt> : null}
    </View>
  );
}

const styles = StyleSheet.create({ list: { gap: space.md }, item: { gap: space.sm } });
