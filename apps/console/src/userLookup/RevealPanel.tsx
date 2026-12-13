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
import { canRevealPii } from "../trust/trustRules";
import { ReasonModal, type ReasonPreset } from "../ui/ReasonModal";
import { Button, Failed, Muted } from "../ui/primitives";

const client = createApiClient(env, navigator.language);
const lookupApi = createUserLookupApi(client);
const adminApi = createAdminApi(client);

/** Reason presets: the English text is what the audit log stores; the label is localized. */
const revealPresets = (): ReasonPreset[] =>
  [
    { label: "lookup.reason.delivery", text: "Delivery inquiry" },
    { label: "lookup.reason.payment", text: "Payment or refund check" },
    { label: "lookup.reason.legal", text: "Law enforcement request" },
    { label: "lookup.reason.other", text: "Other" },
  ].map((p) => ({ label: t(p.label), text: p.text }));

/**
 * Masked by default. Reveal needs ADMIN in the UI and support:pii:reveal on the server, plus a
 * step-up code and a reason that the server stores with the audit event.
 */
export function RevealPanel({ userId, memberNo }: { userId: string; memberNo: string }) {
  const me = useSession();
  const [open, setOpen] = useState(false);
  const [revealed, setRevealed] = useState<RevealedContact | null>(null);
  const [error, setError] = useState<string>();
  const { prompt, modal } = useStepUp();

  if (me === undefined || me === null) return null;
  if (!canRevealPii(me.role)) return <Muted>{t("lookup.revealNoPermission")}</Muted>;

  const reveal = async (reason: string) => {
    setError(undefined);
    setOpen(false);
    try {
      setRevealed(await withStepUp((token) => lookupApi.reveal(userId, reason, stepUpHeaders(token)), prompt, adminApi.stepUp));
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
          <Muted>{t("lookup.revealLogNotice")}</Muted>
          <Button variant="danger" onClick={() => setOpen(true)}>{t("lookup.reveal")}</Button>
        </>
      )}
      {open ? (
        <ReasonModal
          title={t("lookup.revealTitle")}
          body={`${memberNo} · ${t("lookup.revealLogNotice")}`}
          confirmLabel={t("lookup.revealConfirm")}
          confirmVariant="primary"
          presets={revealPresets()}
          onConfirm={(reason) => void reveal(reason)}
          onCancel={() => setOpen(false)}
        />
      ) : null}
      {error ? <Failed message={error} retryLabel={t("c.retry")} onRetry={() => setError(undefined)} /> : null}
    </section>
  );
}
