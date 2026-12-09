import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createTrustApi, SANCTION_STATUSES, USER_SANCTION_KINDS, type SanctionStatus, type SanctionView } from "../api/trust";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, Muted, Panel, TextArea } from "../ui/primitives";
import { canAppeal, expiryFromDays, isSanctionExpired, sanctionDraftError } from "./trustRules";

const trustApi = createTrustApi(createApiClient(env, navigator.language));
const PERMANENT = "PERMANENT";
const EXPIRY_CHOICES = [PERMANENT, "7", "30"] as const;

export function SanctionPanel() {
  const [status, setStatus] = useState<SanctionStatus>("ACTIVE");
  const list = useQuery({ queryKey: ["trust-sanctions", status], queryFn: () => trustApi.sanctions(status) });

  return (
    <section className="mt-8 flex flex-col gap-4">
      <h2 className="text-lg font-semibold">{t("trust.sanctions.title")}</h2>
      <label className="flex flex-col text-sm">
        {t("trust.filterStatus")}
        <select aria-label={t("trust.filterStatus")} value={status} onChange={(e) => setStatus(e.target.value as SanctionStatus)} className="rounded bg-black/[0.05] p-2">
          {SANCTION_STATUSES.map((s) => <option key={s} value={s}>{t(`trust.sanctionStatus.${s}`)}</option>)}
        </select>
      </label>
      {list.isPending ? <Loading label={t("c.loading")} /> : null}
      {list.isError ? <Failed message={errorMessage(list.error)} retryLabel={t("c.retry")} onRetry={() => void list.refetch()} /> : null}
      {list.data?.length === 0 ? <Muted>{t("trust.sanctions.empty")}</Muted> : null}
      <ul className="flex flex-col gap-2">
        {(list.data ?? []).map((s) => (
          <li key={s.id}>
            <SanctionRow sanction={s} />
          </li>
        ))}
      </ul>
      <IssueSanctionForm />
    </section>
  );
}

function SanctionRow({ sanction: s }: { sanction: SanctionView }) {
  const expired = isSanctionExpired(s, Date.now());
  return (
    <Panel className="flex flex-col gap-2">
      <div className="flex flex-wrap items-center justify-between gap-2 text-sm">
        <span className="tabular-nums">
          {s.userId.slice(0, 8)} · {t(`trust.sanctionType.${s.type}`)} · {s.reason}
        </span>
        <span className="flex gap-2">
          <Badge label={t(`trust.sanctionStatus.${expired ? "EXPIRED" : s.status}`)} />
          <Badge label={s.expiresAt ? s.expiresAt.slice(0, 10) : t("trust.permanent")} />
        </span>
      </div>
      {s.appealNote ? <Muted>{t("trust.appealNote", { note: s.appealNote })}</Muted> : null}
      {canAppeal(s) ? <Gate min="ADMIN">{() => <AppealButtons id={s.id} />}</Gate> : null}
      {canAppeal(s) ? <Gate min="ADMIN">{() => <LiftButton id={s.id} />}</Gate> : null}
    </Panel>
  );
}

/** Lifting an active sanction is an ADMIN decision; the server enforces trust:sanction:lift. */
function LiftButton({ id }: { id: string }) {
  const qc = useQueryClient();
  const lift = useMutation({
    mutationFn: () => trustApi.liftSanction(id),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["trust-sanctions"] }),
  });
  return (
    <div className="flex flex-col gap-2">
      <Button variant="ghost" disabled={lift.isPending} onClick={() => lift.mutate()}>
        {t("trust.lift")}
      </Button>
      {lift.isError ? <Failed message={errorMessage(lift.error)} retryLabel={t("c.retry")} onRetry={() => lift.reset()} /> : null}
    </div>
  );
}

/** Appeal decisions need ADMIN; the server enforces trust:sanction:appeal. */
function AppealButtons({ id }: { id: string }) {
  const [note, setNote] = useState("");
  const qc = useQueryClient();
  const appeal = useMutation({
    mutationFn: (decision: "UPHOLD" | "REVERSE") => trustApi.decideAppeal(id, decision, note.trim()),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["trust-sanctions"] }),
  });
  return (
    <div className="flex flex-col gap-2">
      <TextArea label={t("trust.appealNoteLabel")} value={note} onChange={(e) => setNote(e.target.value)} />
      <div className="flex gap-2">
        <Button variant="ghost" disabled={appeal.isPending || note.trim() === ""} onClick={() => appeal.mutate("UPHOLD")}>
          {t("trust.uphold")}
        </Button>
        <Button variant="ghost" disabled={appeal.isPending || note.trim() === ""} onClick={() => appeal.mutate("REVERSE")}>
          {t("trust.reverse")}
        </Button>
      </div>
      {appeal.isError ? <Failed message={errorMessage(appeal.error)} retryLabel={t("c.retry")} onRetry={() => appeal.reset()} /> : null}
    </div>
  );
}

function IssueSanctionForm() {
  const [userId, setUserId] = useState("");
  const [kind, setKind] = useState<(typeof USER_SANCTION_KINDS)[number]>("POSTING_RESTRICTION");
  const [reason, setReason] = useState("");
  const [expiry, setExpiry] = useState<(typeof EXPIRY_CHOICES)[number]>("7");
  const [formError, setFormError] = useState<string | null>(null);
  const qc = useQueryClient();
  const issue = useMutation({
    mutationFn: (body: Parameters<typeof trustApi.issueSanction>[0]) => trustApi.issueSanction(body),
    onSuccess: () => {
      setReason("");
      void qc.invalidateQueries({ queryKey: ["trust-sanctions"] });
    },
  });

  const submit = () => {
    const now = Date.now();
    const expiresAt = expiry === PERMANENT ? null : expiryFromDays(Number(expiry), now);
    const draft = { reason: reason.trim(), expiresAt };
    const key = userId.trim() === "" ? "trust.err.userRequired" : sanctionDraftError(draft, now);
    setFormError(key ? t(key) : null);
    if (key === null) issue.mutate({ subjectType: "USER", targetPublicId: userId.trim(), kind, ...draft });
  };

  return (
    <Gate min="STAFF">
      {() => (
        <Panel className="flex flex-col gap-3">
          <h3 className="font-semibold">{t("trust.sanctions.issue")}</h3>
          <Field label={t("trust.userId")} value={userId} onChange={(e) => setUserId(e.target.value)} />
          <label className="flex flex-col text-sm">
            {t("trust.sanctionTypeLabel")}
            <select aria-label={t("trust.sanctionTypeLabel")} value={kind} onChange={(e) => setKind(e.target.value as (typeof USER_SANCTION_KINDS)[number])} className="rounded bg-black/[0.05] p-2">
              {USER_SANCTION_KINDS.map((k) => <option key={k} value={k}>{t(`trust.sanctionKind.${k}`)}</option>)}
            </select>
          </label>
          <label className="flex flex-col text-sm">
            {t("trust.expiry")}
            <select aria-label={t("trust.expiry")} value={expiry} onChange={(e) => setExpiry(e.target.value as (typeof EXPIRY_CHOICES)[number])} className="rounded bg-black/[0.05] p-2">
              {EXPIRY_CHOICES.map((c) => <option key={c} value={c}>{c === PERMANENT ? t("trust.permanent") : t("trust.days", { days: c })}</option>)}
            </select>
          </label>
          <TextArea label={t("trust.reason")} value={reason} onChange={(e) => setReason(e.target.value)} />
          {formError ? <Muted>{formError}</Muted> : null}
          {issue.isError ? <Failed message={errorMessage(issue.error)} retryLabel={t("c.retry")} onRetry={() => issue.reset()} /> : null}
          <Button disabled={issue.isPending} onClick={submit}>{t("trust.sanctions.submit")}</Button>
        </Panel>
      )}
    </Gate>
  );
}
