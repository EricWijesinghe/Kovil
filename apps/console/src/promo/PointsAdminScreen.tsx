import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createPointsApi, type PointHistoryItem } from "../api/points";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { ReasonModal } from "../ui/ReasonModal";
import { Badge, Button, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { parseAdjust, parseMemberId, signedPoints, type AdjustError } from "./pointsRules";

const pointsApi = createPointsApi(createApiClient(env, navigator.language));
const ERROR_KEY: Record<AdjustError | "member", string> = {
  amount: "promo.points.error.amount",
  reason: "promo.points.error.reason",
  member: "promo.points.error.member",
};

/** Points policy, lifetime totals and per-member history with manual grant and reclaim (A-12, A-13). */
export function PointsAdminScreen() {
  return <Gate min="ADMIN" perm="points:admin:read">{() => <PointsAdmin />}</Gate>;
}

function PointsAdmin() {
  const policy = useQuery({ queryKey: ["points", "policy"], queryFn: () => pointsApi.policy() });
  const totals = useQuery({ queryKey: ["points", "totals"], queryFn: () => pointsApi.totals() });
  const [lookup, setLookup] = useState("");
  const [member, setMember] = useState<number | null>(null);
  const [lookupError, setLookupError] = useState(false);

  const onLookup = (e: FormEvent) => {
    e.preventDefault();
    const id = parseMemberId(lookup);
    setLookupError(id === null);
    setMember(id);
  };

  return (
    <>
      <PageTitle>{t("promo.points.title")}</PageTitle>
      <div className="mb-4 grid grid-cols-2 gap-3 md:grid-cols-4">
        {(["issued", "used", "expired", "reclaimed"] as const).map((k) => (
          <Panel key={k}>
            <Muted>{t(`promo.points.totals.${k}`)}</Muted>
            <p className="text-xl tabular-nums">{totals.data ? signedPoints(totals.data[k]) : "—"}</p>
          </Panel>
        ))}
      </div>
      {policy.isPending ? <Loading label={t("c.loading")} /> : null}
      {policy.isError ? <Failed message={errorMessage(policy.error)} retryLabel={t("c.retry")} onRetry={() => void policy.refetch()} /> : null}
      {policy.data ? (
        <Panel className="mb-4 flex flex-col gap-1 text-sm">
          <h2 className="font-semibold">{t("promo.points.policy.title")}</h2>
          <p>{t("promo.points.policy.review", { text: String(policy.data.reviewTextPoints), photo: String(policy.data.reviewPhotoPoints) })}</p>
          <p>{t("promo.points.policy.ootd", { points: String(policy.data.ootdPoints) })}</p>
          <p>{t("promo.points.policy.comment", { points: String(policy.data.commentPoints), max: String(policy.data.commentDailyMax) })}</p>
          <p>{t("promo.points.policy.expiry", { months: String(policy.data.expiryMonths), min: String(policy.data.minUsePoints) })}</p>
          <Muted>{t("promo.points.policy.readOnly")}</Muted>
        </Panel>
      ) : null}
      <form onSubmit={onLookup} className="mb-4 flex flex-wrap items-end gap-2">
        <Field label={t("promo.points.memberId")} inputMode="numeric" value={lookup} onChange={(e) => setLookup(e.target.value)} />
        <Button type="submit">{t("promo.points.lookup")}</Button>
      </form>
      {lookupError ? <Failed message={t(ERROR_KEY.member)} retryLabel={t("c.retry")} onRetry={() => setLookupError(false)} /> : null}
      {member !== null ? <MemberPoints userId={member} /> : null}
    </>
  );
}

function MemberPoints({ userId }: { userId: number }) {
  const qc = useQueryClient();
  const balance = useQuery({ queryKey: ["points", "balance", userId], queryFn: () => pointsApi.balance(userId) });
  const history = useQuery({ queryKey: ["points", "history", userId], queryFn: () => pointsApi.history(userId) });
  const [mode, setMode] = useState<"grant" | "reclaim" | null>(null);
  // One key per opened form: a double submit or retry replays on the server instead of posting twice.
  const [idem, setIdem] = useState(() => crypto.randomUUID());
  const [points, setPoints] = useState("");
  const [reason, setReason] = useState("");
  const [formError, setFormError] = useState<AdjustError | null>(null);

  const adjust = useMutation({
    mutationFn: (args: { mode: "grant" | "reclaim"; points: number; reason: string }) =>
      args.mode === "grant"
        ? pointsApi.grant(userId, idem, args.points, args.reason)
        : pointsApi.reclaim(userId, idem, args.points, args.reason),
    onSuccess: () => {
      setMode(null);
      setPoints("");
      setReason("");
      setIdem(crypto.randomUUID());
      void qc.invalidateQueries({ queryKey: ["points"] });
    },
  });

  const open = (next: "grant" | "reclaim") => {
    setMode(next);
    setFormError(null);
    setIdem(crypto.randomUUID());
  };

  const submitGrant = (e: FormEvent) => {
    e.preventDefault();
    const parsed = parseAdjust(points, reason);
    if (!parsed.ok) return setFormError(parsed.error);
    adjust.mutate({ mode: "grant", points: parsed.points, reason: parsed.reason });
  };

  const confirmReclaim = (typed: string) => {
    const parsed = parseAdjust(points, typed);
    if (!parsed.ok) return setFormError(parsed.error);
    adjust.mutate({ mode: "reclaim", points: parsed.points, reason: parsed.reason });
  };

  return (
    <Panel className="flex flex-col gap-3">
      <h2 className="font-semibold">{t("promo.points.member.title", { id: String(userId) })}</h2>
      {balance.data ? (
        <p className="text-sm">
          {t("promo.points.member.balance", { points: balance.data.balance.toLocaleString("en-US") })} <Badge label={balance.data.tier} />
        </p>
      ) : null}
      {balance.isError ? <Failed message={errorMessage(balance.error)} retryLabel={t("c.retry")} onRetry={() => void balance.refetch()} /> : null}
      {history.isPending ? <Loading label={t("c.loading")} /> : null}
      {history.isError ? <Failed message={errorMessage(history.error)} retryLabel={t("c.retry")} onRetry={() => void history.refetch()} /> : null}
      {history.data?.length === 0 ? <Muted>{t("promo.points.member.empty")}</Muted> : null}
      <ul className="flex flex-col gap-1 text-sm">
        {(history.data ?? []).map((h: PointHistoryItem) => (
          <li key={h.id} className="flex justify-between tabular-nums">
            <span>{t(`promo.points.kind.${h.kind}`)} · {new Date(h.createdAt).toLocaleDateString("en-US")}</span>
            <span>{signedPoints(h.points)}</span>
          </li>
        ))}
      </ul>
      <div className="flex flex-wrap gap-2">
        <Button variant="ghost" onClick={() => open("grant")}>{t("promo.points.grant")}</Button>
        <Button variant="danger" onClick={() => open("reclaim")}>{t("promo.points.reclaim")}</Button>
      </div>
      {mode === "grant" ? (
        <form onSubmit={submitGrant} className="flex flex-col gap-2">
          <Field label={t("promo.points.amount")} inputMode="numeric" value={points} onChange={(e) => setPoints(e.target.value)} />
          <Field label={t("promo.points.reasonLabel")} value={reason} onChange={(e) => setReason(e.target.value)} />
          {formError ? <Muted>{t(ERROR_KEY[formError])}</Muted> : null}
          <Button type="submit" disabled={adjust.isPending}>{t("promo.points.grant")}</Button>
        </form>
      ) : null}
      {mode === "reclaim" ? (
        <Panel className="flex flex-col gap-2">
          <Field label={t("promo.points.amount")} inputMode="numeric" value={points} onChange={(e) => setPoints(e.target.value)} />
          {formError ? <Muted>{t(ERROR_KEY[formError])}</Muted> : null}
          <ReasonModal
            title={t("promo.points.reclaimTitle", { id: String(userId) })}
            body={t("promo.points.reclaimBody")}
            confirmLabel={t("promo.points.reclaim")}
            onConfirm={confirmReclaim}
            onCancel={() => setMode(null)}
          />
        </Panel>
      ) : null}
      {adjust.isError ? <Failed message={errorMessage(adjust.error)} retryLabel={t("c.retry")} onRetry={() => adjust.reset()} /> : null}
    </Panel>
  );
}
