import { Button, Field, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { inspectReturn } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { validateExchangeWaybill, validateInspectionNote } from "./returns";
import { useSellerAction } from "./useSellerAction";

/** Record the inspection result of received goods; a passed RETURN triggers the refund. */
export function InspectionActions({ id, exchange, onChanged }: { id: string; exchange: boolean; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { busy, failed, run } = useSellerAction(onChanged);
  const [note, setNote] = useState("");
  const [carrier, setCarrier] = useState("");
  const [trackingNo, setTrackingNo] = useState("");
  const [error, setError] = useState<string | null>(null);

  const submit = (passed: boolean) => {
    const problem = validateInspectionNote(note) ?? (passed && exchange ? validateExchangeWaybill(carrier, trackingNo) : null);
    setError(problem);
    if (problem || !token) return;
    const waybill = passed && exchange ? { exchangeCarrier: carrier.trim(), exchangeTrackingNo: trackingNo.trim() } : {};
    void run(() => inspectReturn(token, id, { passed, note: note.trim() || undefined, ...waybill }));
  };

  return (
    <>
      <Field label={t("sellerOps.returns.inspectionNote")} value={note} multiline maxLength={500}
        error={error ? t(error) : undefined} onChangeText={setNote} />
      {exchange ? (
        <>
          <Field label={t("sellerOps.returns.exchangeCarrier")} value={carrier} autoCapitalize="characters" onChangeText={setCarrier} />
          <Field label={t("sellerOps.returns.exchangeTracking")} value={trackingNo} autoCapitalize="characters" onChangeText={setTrackingNo} />
        </>
      ) : null}
      <Button label={t("sellerOps.returns.inspectPassed")} busy={busy} onPress={() => submit(true)} />
      <Button label={t("sellerOps.returns.inspectFailed")} kind="danger" busy={busy} onPress={() => submit(false)} />
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </>
  );
}
