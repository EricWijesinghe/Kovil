import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type ChangeEvent } from "react";
import { errorMessage } from "../api/errors";
import type { ManualPointsBody, MemberPoints } from "../api/points";
import { Button, Failed, Field, Loading, Muted, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { parseManual, wholeNumber } from "./pointsRules";
import { TOTALS_KEY, memberKey, pointsApi } from "./pointsClient";

type ManualMode = "grant" | "reclaim";

/** Member lookup by user id, with the member's history and the manual grant and reclaim actions (A-12, A-13). */
export function MemberPointsPanel() {
  const [draft, setDraft] = useState("");
  const [userId, setUserId] = useState<number | null>(null);
  const lookup = () => {
    const parsed = wholeNumber(draft);
    if (parsed !== null && parsed > 0) setUserId(parsed);
  };
  return (
    <Panel className="flex flex-col gap-3 p-4">
      <h3 className="text-[15px] font-semibold text-ink">{t("pts.member.title")}</h3>
      <form
        className="flex flex-wrap items-end gap-3"
        onSubmit={(e) => {
          e.preventDefault();
          lookup();
        }}
      >
        <Field label={t("pts.member.userId")} inputMode="numeric" value={draft} onChange={(e: ChangeEvent<HTMLInputElement>) => setDraft(e.target.value)} />
        <Button type="submit" variant="ghost">{t("pts.member.lookup")}</Button>
      </form>
      {userId === null ? <Muted>{t("pts.member.empty")}</Muted> : <MemberView key={userId} userId={userId} />}
    </Panel>
  );
}

function MemberView({ userId }: { userId: number }) {
  const member = useQuery({ queryKey: memberKey(userId), queryFn: () => pointsApi.member(userId) });
  const [mode, setMode] = useState<ManualMode | null>(null);
  if (member.isPending) return <Loading label={t("cn.loading")} />;
  if (member.isError) return <Failed message={errorMessage(member.error)} retryLabel={t("cn.retry")} onRetry={() => void member.refetch()} />;
  const data = member.data;
  return (
    <div className="flex flex-col gap-3">
      <div className="grid grid-cols-2 gap-3">
        <Stat label={t("pts.member.balance")} value={data.balance} />
        <Stat label={t("pts.member.owed")} value={data.owed} />
      </div>
      <div className="flex flex-wrap gap-2">
        <Button variant="ghost" onClick={() => setMode("grant")}>{t("pts.member.grant")}</Button>
        <Button variant="danger" onClick={() => setMode("reclaim")}>{t("pts.member.reclaim")}</Button>
      </div>
      {mode ? <ManualForm userId={userId} mode={mode} onDone={() => setMode(null)} onCancel={() => setMode(null)} /> : null}
      <History data={data} />
    </div>
  );
}

function Stat({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-lg border border-black/10 p-3">
      <p className="text-sm text-dim">{label}</p>
      <p className="text-xl font-semibold tabular-nums">{value.toLocaleString()}P</p>
    </div>
  );
}

function ManualForm({ userId, mode, onDone, onCancel }: { userId: number; mode: ManualMode; onDone: () => void; onCancel: () => void }) {
  const qc = useQueryClient();
  const [form, setForm] = useState({ points: "", reason: "" });
  const [errors, setErrors] = useState<string[]>([]);
  // A fresh id per submit: a double click or retry of the same submit posts once on the server.
  const [requestId, setRequestId] = useState(() => crypto.randomUUID());
  const act = useMutation({
    mutationFn: (body: ManualPointsBody) => (mode === "grant" ? pointsApi.grant(userId, body) : pointsApi.reclaim(userId, body)),
    onSuccess: (data: MemberPoints) => {
      qc.setQueryData(memberKey(userId), data);
      void qc.invalidateQueries({ queryKey: TOTALS_KEY });
      setRequestId(crypto.randomUUID());
      onDone();
    },
  });
  const submit = () => {
    const parsed = parseManual({ userId: String(userId), points: form.points, reason: form.reason });
    setErrors(parsed.ok ? [] : parsed.errors);
    if (parsed.ok) act.mutate({ requestId, points: parsed.value.points, reason: parsed.value.reason });
  };
  return (
    <Panel className="flex flex-col gap-3 p-3">
      <p className="text-sm font-medium text-ink">{mode === "grant" ? t("pts.member.grantTitle") : t("pts.member.reclaimTitle")}</p>
      <div className="grid grid-cols-2 gap-3">
        <Field label={t("pts.member.points")} inputMode="numeric" value={form.points} onChange={(e) => setForm({ ...form, points: e.target.value })} />
        <Field label={t("pts.member.reason")} value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
      </div>
      {errors.length > 0 ? <Muted>{errors.map((e) => t(e)).join(", ")}</Muted> : null}
      {act.isError ? <Muted>{errorMessage(act.error)}</Muted> : null}
      <div className="flex gap-2">
        <Button variant={mode === "reclaim" ? "danger" : "primary"} disabled={act.isPending} onClick={submit}>
          {mode === "grant" ? t("pts.member.submitGrant") : t("pts.member.submitReclaim")}
        </Button>
        <Button variant="ghost" onClick={onCancel}>{t("pts.member.cancel")}</Button>
      </div>
    </Panel>
  );
}

function History({ data }: { data: MemberPoints }) {
  if (data.entries.length === 0) return <Muted>{t("pts.member.noHistory")}</Muted>;
  return (
    <ul className="flex flex-col divide-y divide-black/10 text-sm">
      {data.entries.map((e) => (
        <li key={e.id} className="flex flex-wrap items-center justify-between gap-2 py-2">
          <span>
            <span className="tabular-nums text-dim">{e.createdAt.slice(0, 10)}</span>{" "}
            <span className="font-medium text-ink">{t(`pts.kind.${e.kind}`)}</span>
            {e.reason ? <span className="block text-dim">{e.reason}</span> : null}
          </span>
          <span className={`tabular-nums font-medium ${e.points < 0 ? "text-danger" : "text-success"}`}>
            {e.points > 0 ? "+" : ""}
            {e.points.toLocaleString()}P
          </span>
        </li>
      ))}
    </ul>
  );
}
