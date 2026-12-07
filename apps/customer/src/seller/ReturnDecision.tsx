import { Button, Field, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { approveReturn, rejectReturn } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { validateRejectReason } from "./returns";
import { useSellerAction } from "./useSellerAction";

/** Approve, or reject with a required reason (openapi RejectRequest.reason 1-500 chars). */
export function ReturnDecision({ id, onChanged }: { id: string; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { busy, failed, run } = useSellerAction(onChanged);
  const [reason, setReason] = useState("");
  const [error, setError] = useState<string | null>(null);

  const reject = () => {
    const problem = validateRejectReason(reason);
    setError(problem);
    if (problem || !token) return;
    void run(() => rejectReturn(token, id, reason.trim()));
  };

  return (
    <>
      <Button label={t("sellerOps.returns.approve")} busy={busy} onPress={() => token && void run(() => approveReturn(token, id))} />
      <Field label={t("sellerOps.returns.rejectReason")} value={reason} multiline maxLength={500}
        error={error ? t(error) : undefined} onChangeText={setReason} />
      <Button label={t("sellerOps.returns.reject")} kind="danger" busy={busy} onPress={reject} />
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </>
  );
}
