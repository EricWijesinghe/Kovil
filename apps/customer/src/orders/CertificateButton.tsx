import { Button, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { useT } from "../i18n";
import { shareCancelCertificate } from "./certificate";

/** Cancellation certificate (PDF) for a refunded order: the bank asks for it when a refund is missing. */
export function CertificateButton({ token, orderId }: { token: string | undefined; orderId: string }) {
  const { t } = useT();
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const run = async () => {
    if (!token) return;
    setBusy(true);
    setFailed(false);
    try {
      await shareCancelCertificate(token, orderId);
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <Button label={t("c2.cancel.certificate")} kind="glass" busy={busy} onPress={() => void run()} />
      {failed ? (
        <Txt variant="caption" tone={color.urgency.text} accessibilityLiveRegion="polite">
          {t("c2.cancel.certificateError")}
        </Txt>
      ) : null}
    </>
  );
}
