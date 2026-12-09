import { Badge, Button, Txt, color } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { ShipmentView } from "../api/shipping";
import { useT } from "../i18n";
import { carrierKo, carrierName } from "./carriers";
import { buildTimeline, formatScanTime, type StepState, type TimelineStep } from "./timeline";
import { useShipments } from "./useShipments";

/** Tracking timeline for every waybill of one order. Renders nothing without a session token. */
export function OrderTimeline({ token, orderId }: { token: string | undefined; orderId: string }) {
  const { t } = useT();
  const { state, reload } = useShipments(token, orderId);
  if (!token) return null;
  if (state.status === "loading") return <Txt variant="caption" dim>{t("notify.tracking.loading")}</Txt>;
  if (state.status === "error") {
    return (
      <View style={styles.col}>
        <Txt variant="caption" dim>{t("notify.tracking.error")}</Txt>
        <Button label={t("c.retry")} kind="glass" onPress={reload} />
      </View>
    );
  }
  if (state.shipments.length === 0) return <Txt variant="caption" dim>{t("notify.tracking.notShipped")}</Txt>;
  return (
    <View style={styles.col}>
      {state.shipments.map((s) => <ShipmentTrack key={s.id} shipment={s} />)}
    </View>
  );
}

/** One waybill: carrier in English with Korean in small print, then each step with its scan place and time. */
export function ShipmentTrack({ shipment }: { shipment: ShipmentView }) {
  const { t } = useT();
  const { steps, exception } = buildTimeline(shipment.status, shipment.events);
  return (
    <View style={styles.col}>
      <Txt>{t("notify.tracking.waybill", { carrier: carrierName(shipment.carrier, t), trackingNo: shipment.trackingNo })}</Txt>
      {carrierKo(shipment.carrier) ? <Txt variant="caption" dim>{carrierKo(shipment.carrier)}</Txt> : null}
      {exception ? <Badge label={t("notify.tracking.exception")} tone={color.danger} /> : null}
      {steps.map((step) => <StepRow key={step.status} step={step} />)}
    </View>
  );
}

function StepRow({ step }: { step: TimelineStep }) {
  const { t, locale } = useT();
  const label = t(`notify.tracking.status.${step.status}`);
  const stateLabel = t(`notify.tracking.state.${step.state}`);
  const scan = step.event
    ? [step.event.location, formatScanTime(step.event.occurredAt, locale)].filter((part): part is string => Boolean(part)).join(" · ")
    : "";
  return (
    <View accessible accessibilityLabel={`${label}, ${stateLabel}${scan ? `, ${scan}` : ""}`} style={styles.row}>
      <View style={[styles.dot, dotStyle(step.state)]} />
      <View style={styles.step}>
        <Txt variant="body" faint={step.state === "todo"}>{label}</Txt>
        {scan ? <Txt variant="caption" dim>{scan}</Txt> : null}
      </View>
    </View>
  );
}

const dotStyle = (state: StepState) => (state === "todo" ? styles.dotTodo : state === "current" ? styles.dotCurrent : styles.dotDone);

const styles = StyleSheet.create({
  col: { gap: 6 },
  row: { flexDirection: "row", alignItems: "flex-start", gap: 10 },
  step: { flex: 1, gap: 2 },
  dot: { width: 10, height: 10, borderRadius: 5, marginTop: 6 },
  dotDone: { backgroundColor: color.warning.bg },
  dotCurrent: { backgroundColor: color.warning.bg, borderWidth: 2, borderColor: color.text },
  dotTodo: { backgroundColor: color.textFaint },
});
