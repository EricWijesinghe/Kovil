import { Button, Field, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { inspectReturn, type ReturnKind } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { ReturnCarrierChips } from "./ReturnCarrierChips";
import { exchangeShipmentProblem, validateInspectionNote } from "./returns";
import { useSellerAction } from "./useSellerAction";

/**
 * Record the inspection of received goods. A passed RETURN triggers the refund; a passed EXCHANGE
 * needs the exchange shipment's courier and tracking number.
 */
export function InspectionActions({ id, kind, onChanged }: { id: string; kind: ReturnKind; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { busy, failed, run } = useSellerAction(onChanged);
  const [note, setNote] = useState("");
  const [carrier, setCarrier] = useState<string | null>(null);
  const [trackingNo, setTrackingNo] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [shipmentError, setShipmentError] = useState<string | null>(null);

  const submit = (passed: boolean) => {
    const noteProblem = validateInspectionNote(note);
    const shipmentProblem = exchangeShipmentProblem(kind, passed, carrier, trackingNo);
    setError(noteProblem);
    setShipmentError(shipmentProblem);
    if (noteProblem || shipmentProblem || !token) return;
    const exchange = kind === "EXCHANGE" && passed && carrier
      ? { exchangeCarrier: carrier, exchangeTrackingNo: trackingNo.trim() }
      : {};
    void run(() => inspectReturn(token, id, { passed, note: note.trim() || undefined, ...exchange }));
  };

  return (
    <>
      <Field label={t("sellerOps.returns.inspectionNote")} value={note} multiline maxLength={500}
        error={error ? t(error) : undefined} onChangeText={setNote} />
      {kind === "EXCHANGE" ? (
        <>
          <Txt variant="caption">{t("sellerOps.returns.exchange.title")}</Txt>
          <ReturnCarrierChips selected={carrier} onSelect={setCarrier} />
          <Field label={t("sellerOps.returns.exchange.trackingNo")} value={trackingNo} maxLength={40}
            error={shipmentError ? t(shipmentError) : undefined} onChangeText={setTrackingNo} />
        </>
      ) : null}
      <Button label={t("sellerOps.returns.inspectPassed")} busy={busy} onPress={() => submit(true)} />
      <Button label={t("sellerOps.returns.inspectFailed")} kind="danger" busy={busy} onPress={() => submit(false)} />
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </>
  );
}
