import { Button, Field, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { shipExchangeReturn } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { EXCHANGE_CARRIERS, validateExchangeShipment } from "./returns";
import { useSellerAction } from "./useSellerAction";

/** Enter the courier and tracking number of the replacement item (S-29 exchange shipment). */
export function ExchangeShipmentForm({ id, onChanged }: { id: string; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { busy, failed, run } = useSellerAction(onChanged);
  const [carrier, setCarrier] = useState<string | null>(null);
  const [trackingNo, setTrackingNo] = useState("");
  const [error, setError] = useState<string | null>(null);

  const submit = () => {
    const problem = validateExchangeShipment(carrier, trackingNo);
    setError(problem);
    if (problem || !carrier || !token) return;
    void run(() => shipExchangeReturn(token, id, { carrier, trackingNo: trackingNo.trim() }));
  };

  return (
    <>
      <Txt variant="caption">{t("sellerDash.ship.carrier")}</Txt>
      {EXCHANGE_CARRIERS.map((code) => (
        <Button key={code} label={code} kind={carrier === code ? "primary" : "glass"} onPress={() => setCarrier(code)} />
      ))}
      <Field label={t("sellerDash.ship.tracking")} value={trackingNo} maxLength={40} autoCapitalize="characters"
        error={error ? t(error) : undefined} onChangeText={setTrackingNo} />
      <Button label={t("order.markShipped")} busy={busy} onPress={submit} />
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </>
  );
}
