import { useState } from "react";
import { createAdminApi } from "../api/admin";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createUserLookupApi, type RevealedContact } from "../api/userLookup";
import { useStepUp } from "../auth/StepUpModal";
import { withStepUp, stepUpHeaders } from "../auth/stepUp";
import { useSession } from "../auth/useSession";
import { t } from "../i18n/useT";
import { canRevealPii, hasText } from "../trust/trustRules";
import { Button, Failed, Muted, TextArea } from "../ui/primitives";

const client = createApiClient(env, navigator.language);
const lookupApi = createUserLookupApi(client);
const adminApi = createAdminApi(client);

/**
 * Masked by default. Reveal needs ADMIN in the UI and support:pii:reveal on the server,
 * plus a step-up code and a written reason that the server stores with the audit event.
 */
export type RevealFn = (reason: string, headers?: Record<string, string>) => Promise<RevealedContact>;

/** Default reveal targets a user account; sellers pass their own reveal call. */
const userReveal = (userId: string): RevealFn => (reason, headers) => lookupApi.reveal(userId, reason, headers);

export function RevealPanel({ userId, reveal: revealFn }: { userId: string; reveal?: RevealFn }) {
  const revealContact = revealFn ?? userReveal(userId);
  const me = useSession();
  const [reason, setReason] = useState("");
  const [revealed, setRevealed] = useState<RevealedContact | null>(null);
  const [error, setError] = useState<string>();
  const { prompt, modal } = useStepUp();

  if (me === undefined || me === null) return null;
  if (!canRevealPii(me.role)) return <Muted>{t("lookup.revealNoPermission")}</Muted>;

  const reveal = async () => {
    setError(undefined);
    try {
      const body = reason.trim();
      setRevealed(await withStepUp((token) => revealContact(body, stepUpHeaders(token)), prompt, adminApi.stepUp));
      setReason("");
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  return (
    <section className="flex flex-col gap-3">
      {modal}
      {revealed ? (
        <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
          <dt className="text-dim">{t("lookup.phone")}</dt>
          <dd className="tabular-nums">{revealed.phone ?? "—"}</dd>
          <dt className="text-dim">{t("lookup.email")}</dt>
          <dd className="tabular-nums">{revealed.email ?? "—"}</dd>
        </dl>
      ) : null}
      {revealed ? (
        <Button variant="ghost" onClick={() => setRevealed(null)}>{t("lookup.hide")}</Button>
      ) : (
        <>
          <TextArea label={t("lookup.revealReason")} value={reason} onChange={(e) => setReason(e.target.value)} />
          <Button variant="danger" disabled={!hasText(reason)} onClick={() => void reveal()}>
            {t("lookup.reveal")}
          </Button>
        </>
      )}
      {error ? <Failed message={error} retryLabel={t("c.retry")} onRetry={() => setError(undefined)} /> : null}
    </section>
  );
}
