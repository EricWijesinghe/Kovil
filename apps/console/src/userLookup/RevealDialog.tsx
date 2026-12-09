import { useState } from "react";
import { createAdminApi } from "../api/admin";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createUserLookupApi, REVEAL_PURPOSES, type MaskedMember, type RevealedContact, type RevealPurpose } from "../api/userLookup";
import { useStepUp } from "../auth/StepUpModal";
import { stepUpHeaders, withStepUp } from "../auth/stepUp";
import { t } from "../i18n/useT";
import { Button, Failed, Muted, TextArea } from "../ui/primitives";
import { canSubmitReveal } from "./revealRules";

const client = createApiClient(env, navigator.language);
const lookupApi = createUserLookupApi(client);
const adminApi = createAdminApi(client);

interface RevealDialogProps {
  member: MaskedMember;
  onRevealed: (contact: RevealedContact) => void;
  onClose: () => void;
}

/** Purpose radio plus a required reason. Submitting needs a step-up code, then the server audits the view. */
export function RevealDialog({ member, onRevealed, onClose }: RevealDialogProps) {
  const [purpose, setPurpose] = useState<RevealPurpose | null>(null);
  const [reason, setReason] = useState("");
  const [error, setError] = useState<string>();
  const { prompt, modal } = useStepUp();
  const ready = canSubmitReveal(purpose, reason);

  const submit = async () => {
    if (purpose === null) return;
    setError(undefined);
    try {
      const body = reason.trim();
      const contact = await withStepUp((token) => lookupApi.reveal(member.id, purpose, body, stepUpHeaders(token)), prompt, adminApi.stepUp);
      onRevealed(contact);
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  return (
    <div role="dialog" aria-modal="true" aria-labelledby="reveal-title" className="fixed inset-0 z-40 flex items-center justify-center bg-black/30 p-4">
      {modal}
      <div className="glass w-full max-w-md rounded-2xl bg-white p-5 flex flex-col gap-4">
        <h2 id="reveal-title" className="font-semibold">{t("lookup.revealTitle")}</h2>
        <Muted>{t("lookup.revealNote")}</Muted>
        <fieldset className="flex flex-col gap-2">
          <legend className="text-sm font-semibold">{t("lookup.purposeTitle")}</legend>
          {REVEAL_PURPOSES.map((p) => (
            <label key={p} className="flex items-center gap-2 text-sm">
              <input type="radio" name="reveal-purpose" value={p} checked={purpose === p} onChange={() => setPurpose(p)} />
              {t(`lookup.purpose.${p}`)}
            </label>
          ))}
        </fieldset>
        <TextArea label={t("lookup.revealReason")} value={reason} onChange={(e) => setReason(e.target.value)} />
        {error ? <Failed message={error} retryLabel={t("c.retry")} onRetry={() => setError(undefined)} /> : null}
        <div className="flex justify-end gap-2">
          <Button variant="ghost" onClick={onClose}>{t("lookup.revealCancel")}</Button>
          <Button variant="danger" disabled={!ready} onClick={() => void submit()}>{t("lookup.revealConfirm")}</Button>
        </div>
      </div>
    </div>
  );
}
