import { Button, Field, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { schedulePickupReturn } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { ReturnCarrierChips } from "./ReturnCarrierChips";
import { validateShipment } from "./returns";
import { useSellerAction } from "./useSellerAction";

/** Approved claim: record the courier and tracking number of the return shipment. */
export function ReturnPickup({ id, onChanged }: { id: string; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { busy, failed, run } = useSellerAction(onChanged);
  const [carrier, setCarrier] = useState<string | null>(null);
  const [trackingNo, setTrackingNo] = useState("");
  const [error, setError] = useState<string | null>(null);

  const submit = () => {
    const problem = validateShipment(carrier, trackingNo);
    setError(problem);
    if (problem || !token || !carrier) return;
    void run(() => schedulePickupReturn(token, id, { carrier, trackingNo: trackingNo.trim() }));
  };

  return (
    <>
      <Txt variant="caption">{t("sellerOps.returns.pickup.title")}</Txt>
      <ReturnCarrierChips selected={carrier} onSelect={setCarrier} />
      <Field label={t("sellerOps.returns.pickup.trackingNo")} value={trackingNo} maxLength={40}
        error={error ? t(error) : undefined} onChangeText={setTrackingNo} />
      <Button label={t("sellerOps.returns.pickup.submit")} busy={busy} onPress={submit} />
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </>
  );
}
