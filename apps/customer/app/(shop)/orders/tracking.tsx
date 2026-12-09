import { Screen, Txt } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useSession } from "../../../src/session/SessionProvider";
import { useT } from "../../../src/i18n";
import { OrderTimeline } from "../../../src/shipping/OrderTimeline";

/** Carrier tracking for one order (c-tracking). Shows every waybill's status steps. */
export default function OrderTrackingScreen() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const { token } = useSession();
  return (
    <Screen>
      <Txt variant="title">{t("notify.tracking.title")}</Txt>
      <OrderTimeline token={token} orderId={id} />
    </Screen>
  );
}
