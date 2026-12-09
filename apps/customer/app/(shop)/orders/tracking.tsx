import { Failed, GlassCard, Loading, Screen, Txt } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { ShipmentTrack } from "../../../src/shipping/OrderTimeline";
import { useShipments } from "../../../src/shipping/useShipments";

/** Delivery tracking for one order, every waybill with its scan steps (c-tracking). */
export default function TrackingScreen() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const { token } = useSession();
  const { state, reload } = useShipments(token, id ?? "");

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("notify.tracking.error")} retryLabel={t("c.retry")} onRetry={reload} /></Screen>;
  if (state.shipments.length === 0) return <Screen><Txt variant="caption" dim>{t("notify.tracking.notShipped")}</Txt></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("notify.tracking.title")}</Txt>
      {state.shipments.map((s) => (
        <GlassCard key={s.id}>
          <ShipmentTrack shipment={s} />
        </GlassCard>
      ))}
    </Screen>
  );
}
