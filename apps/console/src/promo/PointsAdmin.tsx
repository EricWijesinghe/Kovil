import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type ChangeEvent } from "react";
import { errorMessage } from "../api/errors";
import type { PointPolicy, PointsTotals } from "../api/points";
import { Button, Failed, Field, Loading, Muted, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { parsePolicy, type PolicyForm } from "./pointsRules";
import { MemberPointsPanel } from "./MemberPointsPanel";
import { POLICY_KEY, TOTALS_KEY, pointsApi } from "./pointsClient";

/** Points tab of the coupon and points admin: totals, earn policy, and per-member history. */
export function PointsAdmin() {
  const totals = useQuery({ queryKey: TOTALS_KEY, queryFn: () => pointsApi.totals() });
  const policy = useQuery({ queryKey: POLICY_KEY, queryFn: () => pointsApi.policy() });
  return (
    <div className="flex flex-col gap-4">
      {totals.isPending ? <Loading label={t("cn.loading")} /> : null}
      {totals.isError ? <Failed message={errorMessage(totals.error)} retryLabel={t("cn.retry")} onRetry={() => void totals.refetch()} /> : null}
      {totals.data ? <TotalsCards totals={totals.data} /> : null}
      <div className="grid gap-4 lg:grid-cols-2">
        {policy.isPending ? <Loading label={t("cn.loading")} /> : null}
        {policy.isError ? <Failed message={errorMessage(policy.error)} retryLabel={t("cn.retry")} onRetry={() => void policy.refetch()} /> : null}
        {policy.data ? <PolicyPanel key={JSON.stringify(policy.data)} policy={policy.data} /> : null}
        <MemberPointsPanel />
      </div>
    </div>
  );
}

function TotalsCards({ totals }: { totals: PointsTotals }) {
  const cards = [
    { label: t("pts.kpi.issued"), value: totals.issued },
    { label: t("pts.kpi.used"), value: totals.used },
    { label: t("pts.kpi.gone"), value: totals.expiredOrReclaimed },
  ];
  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
      {cards.map((c) => (
        <Panel key={c.label} className="flex flex-col gap-2 p-4">
          <p className="text-sm font-medium text-dim">{c.label}</p>
          <p className="text-3xl font-semibold tabular-nums tracking-tight">{c.value.toLocaleString()}P</p>
          <Muted>{totals.month}</Muted>
        </Panel>
      ))}
    </div>
  );
}

function PolicyPanel({ policy }: { policy: PointPolicy }) {
  const qc = useQueryClient();
  const [form, setForm] = useState<PolicyForm>({
    reviewTextPoints: String(policy.reviewTextPoints),
    reviewPhotoPoints: String(policy.reviewPhotoPoints),
    ootdPoints: String(policy.ootdPoints),
    commentPoints: String(policy.commentPoints),
    commentDailyMax: String(policy.commentDailyMax),
    validityMonths: String(policy.validityMonths),
  });
  const [errors, setErrors] = useState<string[]>([]);
  const [saved, setSaved] = useState(false);
  const save = useMutation({
    mutationFn: (body: PointPolicy) => pointsApi.changePolicy(body),
    onSuccess: () => {
      setSaved(true);
      void qc.invalidateQueries({ queryKey: POLICY_KEY });
    },
  });
  const set = (k: keyof PolicyForm) => (e: ChangeEvent<HTMLInputElement>) => {
    setSaved(false);
    setForm({ ...form, [k]: e.target.value });
  };
  const submit = () => {
    const parsed = parsePolicy(form);
    setErrors(parsed.ok ? [] : parsed.errors);
    if (parsed.ok) save.mutate(parsed.value);
  };
  return (
    <Panel className="flex flex-col gap-3 p-4">
      <h3 className="text-[15px] font-semibold text-ink">{t("pts.policy.title")}</h3>
      <div className="grid grid-cols-2 gap-3">
        <Field label={t("pts.policy.textReview")} inputMode="numeric" value={form.reviewTextPoints} onChange={set("reviewTextPoints")} />
        <Field label={t("pts.policy.photoReview")} inputMode="numeric" value={form.reviewPhotoPoints} onChange={set("reviewPhotoPoints")} />
        <Field label={t("pts.policy.ootd")} inputMode="numeric" value={form.ootdPoints} onChange={set("ootdPoints")} />
        <Field label={t("pts.policy.comment")} inputMode="numeric" value={form.commentPoints} onChange={set("commentPoints")} />
        <Field label={t("pts.policy.dailyLimit")} inputMode="numeric" value={form.commentDailyMax} onChange={set("commentDailyMax")} />
        <Field label={t("pts.policy.validity")} inputMode="numeric" value={form.validityMonths} onChange={set("validityMonths")} />
      </div>
      {errors.length > 0 ? <Muted>{errors.map((e) => t(e)).join(", ")}</Muted> : null}
      {save.isError ? <Muted>{errorMessage(save.error)}</Muted> : null}
      {saved ? <Muted>{t("pts.policy.saved")}</Muted> : null}
      <div>
        <Button onClick={submit} disabled={save.isPending}>{t("pts.policy.save")}</Button>
      </div>
    </Panel>
  );
}
