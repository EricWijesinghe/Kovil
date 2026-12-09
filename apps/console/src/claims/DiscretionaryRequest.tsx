import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Button, Field, Muted, Panel, TextArea } from "../ui/primitives";
import { isDiscretionaryValid, parseRefundAmount, validateDiscretionary } from "./claimRules";
import type { ClaimApi } from "./claimApi";

/** A-16: CS asks for a discretionary refund. Nothing is refunded until finance approves. */
export function DiscretionaryRequest({ api, returnId }: { api: ClaimApi; returnId: string }) {
  const qc = useQueryClient();
  const [amount, setAmount] = useState("");
  const [reason, setReason] = useState("");
  const [touched, setTouched] = useState(false);
  const errors = validateDiscretionary(amount, reason);
  const m = useMutation({
    mutationFn: () => api.requestDiscretionary(returnId, { amountKrw: parseRefundAmount(amount) ?? 0, reason: reason.trim() }),
    onSuccess: () => {
      setAmount("");
      setReason("");
      setTouched(false);
      void qc.invalidateQueries({ queryKey: ["claims", "pending-refunds"] });
    },
  });
  const submit = (e: FormEvent) => {
    e.preventDefault();
    setTouched(true);
    if (isDiscretionaryValid(errors)) m.mutate();
  };
  return (
    <Panel className="flex flex-col gap-3">
      <h2 className="font-medium">{t("claim.discretionary.title")}</h2>
      <form className="flex flex-col gap-3" onSubmit={submit} noValidate>
        <Field label={t("claim.discretionary.amount")} inputMode="numeric" value={amount} onChange={(e) => setAmount(e.target.value)} aria-invalid={touched && errors.amount} />
        {touched && errors.amount ? <p role="alert" className="text-sm text-danger">{t("claim.discretionary.invalidAmount")}</p> : null}
        <TextArea label={t("claim.discretionary.reason")} value={reason} maxLength={500} onChange={(e) => setReason(e.target.value)} />
        {touched && errors.reason ? <p role="alert" className="text-sm text-danger">{t("claim.discretionary.invalidReason")}</p> : null}
        <Muted>{t("claim.discretionary.note")}</Muted>
        {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
        {m.isSuccess ? <p role="status" className="text-sm text-success">{t("claim.discretionary.sent")}</p> : null}
        <Button type="submit" variant="danger" disabled={m.isPending}>{t("claim.discretionary.submit")}</Button>
      </form>
    </Panel>
  );
}
