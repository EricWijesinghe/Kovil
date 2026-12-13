import { useState, type FormEvent } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { client } from "../api/instance";
import { createPointsApi, type MemberPoints as MemberPointsView } from "../api/points";
import { errorMessage } from "../api/errors";
import { ReasonModal } from "../ui/ReasonModal";
import { Badge, Button, Failed, Field, Loading, Muted, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";

const pointsApi = createPointsApi(client);
const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** Member lookup by public id with history, manual grant and reclaim (reclaim asks for a reason). */
export function MemberPoints({ canWrite }: { canWrite: boolean }) {
  const [draft, setDraft] = useState("");
  const [memberId, setMemberId] = useState<string | null>(null);
  const submit = (e: FormEvent) => {
    e.preventDefault();
    setMemberId(draft.trim());
  };
  return (
    <Panel className="flex flex-col gap-4">
      <h2 className="text-lg font-semibold">{t("pts.member.title")}</h2>
      <form className="flex flex-wrap items-end gap-3" onSubmit={submit}>
        <Field label={t("pts.member.id")} value={draft} onChange={(e) => setDraft(e.target.value)} />
        <Button type="submit" disabled={!UUID_RE.test(draft.trim())}>{t("pts.member.search")}</Button>
      </form>
      {memberId && UUID_RE.test(memberId) ? <MemberDetail memberId={memberId} canWrite={canWrite} /> : null}
    </Panel>
  );
}

function MemberDetail({ memberId, canWrite }: { memberId: string; canWrite: boolean }) {
  const qc = useQueryClient();
  const q = useQuery({ queryKey: ["points-member", memberId], queryFn: () => pointsApi.member(memberId) });
  const refresh = () => qc.invalidateQueries({ queryKey: ["points-member", memberId] });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const m = q.data;
  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center gap-3">
        <span className="text-lg font-semibold tabular-nums">{m.balance.toLocaleString()} {t("pts.unit")}</span>
        <Badge label={m.tier} />
      </div>
      {canWrite ? <Adjust memberId={memberId} onDone={refresh} /> : null}
      <History m={m} />
    </div>
  );
}

function Adjust({ memberId, onDone }: { memberId: string; onDone: () => void }) {
  const [points, setPoints] = useState("");
  const [grantReason, setGrantReason] = useState("");
  const [reclaiming, setReclaiming] = useState(false);
  const amount = Number(points);
  const validAmount = Number.isInteger(amount) && amount > 0;
  const grant = useMutation({
    mutationFn: () => pointsApi.grant(memberId, amount, grantReason.trim()),
    onSuccess: () => {
      setPoints("");
      setGrantReason("");
      onDone();
    },
  });
  const reclaim = useMutation({
    mutationFn: (reason: string) => pointsApi.reclaim(memberId, amount, reason),
    onSuccess: () => {
      setPoints("");
      onDone();
    },
  });
  const onGrant = (e: FormEvent) => {
    e.preventDefault();
    grant.mutate();
  };
  return (
    <div className="flex flex-col gap-3">
      <form className="grid gap-3 sm:grid-cols-[1fr_2fr_auto]" onSubmit={onGrant}>
        <Field label={t("pts.adjust.points")} inputMode="numeric" value={points} onChange={(e) => setPoints(e.target.value)} />
        <Field label={t("pts.adjust.reason")} value={grantReason} onChange={(e) => setGrantReason(e.target.value)} />
        <div className="flex items-end gap-2">
          <Button type="submit" disabled={!validAmount || grantReason.trim() === "" || grant.isPending}>{t("pts.adjust.grant")}</Button>
          <Button variant="ghost" disabled={!validAmount || reclaim.isPending} onClick={() => setReclaiming(true)}>
            {t("pts.adjust.reclaim")}
          </Button>
        </div>
      </form>
      {grant.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(grant.error)}</p> : null}
      {reclaim.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(reclaim.error)}</p> : null}
      {reclaiming ? (
        <ReclaimModal
          memberId={memberId}
          points={amount}
          onConfirm={(reason) => {
            setReclaiming(false);
            reclaim.mutate(reason);
          }}
          onCancel={() => setReclaiming(false)}
        />
      ) : null}
    </div>
  );
}

/** Danger confirm for a manual reclaim. The target post line is omitted: adjustments carry no post reference. */
function ReclaimModal({ memberId, points, onConfirm, onCancel }: { memberId: string; points: number; onConfirm: (reason: string) => void; onCancel: () => void }) {
  return (
    <ReasonModal
      title={t("pts.reclaim.title", { member: memberId })}
      danger
      summary={<Field label={t("pts.reclaim.points")} value={`${points.toLocaleString()} ${t("pts.unit")}`} readOnly />}
      confirmLabel={t("pts.adjust.reclaim")}
      onConfirm={onConfirm}
      onCancel={onCancel}
    />
  );
}

function History({ m }: { m: MemberPointsView }) {
  return (
    <div className="grid gap-4 md:grid-cols-2">
      <section aria-label={t("pts.history.title")} className="flex flex-col gap-2">
        <h3 className="font-medium">{t("pts.history.title")}</h3>
        {m.history.length === 0 ? <Muted>{t("pts.history.empty")}</Muted> : null}
        {m.history.map((h) => (
          <div key={h.id} className="flex justify-between gap-2 text-sm">
            <span>{t(`pts.kind.${h.kind}`)}</span>
            <span className="tabular-nums">{h.points.toLocaleString()}</span>
          </div>
        ))}
      </section>
      <section aria-label={t("pts.adjustments.title")} className="flex flex-col gap-2">
        <h3 className="font-medium">{t("pts.adjustments.title")}</h3>
        {m.adjustments.length === 0 ? <Muted>{t("pts.history.empty")}</Muted> : null}
        {m.adjustments.map((a) => (
          <div key={a.id} className="text-sm">
            <span className="font-medium">{t(`pts.direction.${a.direction}`)}</span>{" "}
            <span className="tabular-nums">{a.points.toLocaleString()}</span>
            <span className="block text-dim">{a.reason} · {a.createdAt.slice(0, 10)}</span>
          </div>
        ))}
      </section>
    </div>
  );
}
