import { useEffect, useState, type ReactNode } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { client } from "../api/instance";
import { createPointsApi, type PointsPolicy } from "../api/points";
import { errorMessage } from "../api/errors";
import { hasPermission } from "../api/permissions";
import { usePermissions } from "../auth/usePermissions";
import { Gate } from "../ui/Gate";
import { Failed, Loading, Panel } from "../ui/primitives";
import { MemberPoints } from "../points/MemberPoints";
import { t } from "../i18n/useT";

const pointsApi = createPointsApi(client);
const TOTALS_KEY = ["points-totals"];
const POLICY_KEY = ["points-policy"];

type PolicyField = keyof PointsPolicy;
const POLICY_FIELDS: PolicyField[] = [
  "minUsePoints",
  "reviewTextPoints",
  "reviewPhotoPoints",
  "reviewMinChars",
  "ootdPoints",
  "commentPoints",
  "commentDailyMax",
  "reclaimWindowDays",
  "expiryMonths",
];

/** Points menu (ADMIN writes, STAFF reads): policy table, totals and member history with manual adjustments. */
export function PointsPanel() {
  return (
    <Gate min="STAFF" perm="points:admin:read">
      {() => <PointsView />}
    </Gate>
  );
}

function PointsView() {
  const perms = usePermissions(true);
  const canWrite = hasPermission(perms.data, "points:admin:write");
  return (
    <>
      <div className="flex flex-col gap-4">
        <Totals />
        <PolicyPanel canWrite={canWrite} />
        <MemberPoints canWrite={canWrite} />
      </div>
    </>
  );
}

function Totals() {
  const q = useQuery({ queryKey: TOTALS_KEY, queryFn: () => pointsApi.totals() });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  // Prototype a-points: issued, used, and expired plus reclaimed ("소멸·회수").
  const cells: Array<[string, number]> = [
    [t("pts.totals.issued"), q.data.issued],
    [t("pts.totals.used"), q.data.used],
    [t("pts.totals.expiredReclaimed"), q.data.expired + q.data.reclaimed],
  ];
  return (
    <dl className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
      {cells.map(([label, value]) => (
        <Panel key={label} className="p-4">
          <dt className="text-[13px] text-dim">{label}</dt>
          <dd className="mt-1 text-[28px] leading-[1.2] font-bold tabular-nums">
            {value.toLocaleString()}
            <span className="ms-1 text-base font-medium">{t("pts.unit")}</span>
          </dd>
        </Panel>
      ))}
    </dl>
  );
}

/** Prototype a-points policy table: each amount is an inline cell, saved on blur or Enter. */
function PolicyPanel({ canWrite }: { canWrite: boolean }) {
  const qc = useQueryClient();
  const q = useQuery({ queryKey: POLICY_KEY, queryFn: () => pointsApi.policy() });
  const [draft, setDraft] = useState<Record<PolicyField, string> | null>(null);
  useEffect(() => {
    if (q.data) setDraft(Object.fromEntries(POLICY_FIELDS.map((f) => [f, String(q.data[f])])) as Record<PolicyField, string>);
  }, [q.data]);
  const save = useMutation({
    mutationFn: (policy: PointsPolicy) => pointsApi.savePolicy(policy),
    onSuccess: (saved) => qc.setQueryData(POLICY_KEY, saved),
  });
  if (q.isPending || draft === null) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const policy = q.data;
  const commit = (field: PolicyField) => {
    const next = Number(draft[field]);
    if (!Number.isInteger(next) || next < 0 || next === policy[field]) {
      setDraft({ ...draft, [field]: String(policy[field]) });
      return;
    }
    save.mutate({ ...policy, [field]: next });
  };
  const cell = (field: PolicyField, suffix: string) => (
    <input
      aria-label={t(`pts.policy.${field}`)}
      inputMode="numeric"
      disabled={!canWrite || save.isPending}
      value={draft[field]}
      onChange={(e) => setDraft({ ...draft, [field]: e.target.value })}
      onBlur={() => commit(field)}
      onKeyDown={(e) => {
        if (e.key === "Enter") (e.target as HTMLInputElement).blur();
      }}
      className="ed w-20 rounded border border-dashed border-[#cccccc] bg-white px-2 py-0.5 text-right tabular-nums focus:border-solid focus:border-ink disabled:opacity-60"
      data-suffix={suffix}
    />
  );
  const rows: Array<{ key: string; activity: string; points: PolicyField; condition: ReactNode }> = [
    { key: "text", activity: t("pts.policy.row.reviewText"), points: "reviewTextPoints",
      condition: <>{t("pts.policy.cond.reviewText.before")} {cell("reviewMinChars", "")} {t("pts.policy.cond.reviewText.after")}</> },
    { key: "photo", activity: t("pts.policy.row.reviewPhoto"), points: "reviewPhotoPoints", condition: t("pts.policy.cond.photo") },
    { key: "ootd", activity: t("pts.policy.row.ootd"), points: "ootdPoints", condition: t("pts.policy.cond.ootd") },
    { key: "comment", activity: t("pts.policy.row.comment"), points: "commentPoints",
      condition: <>{t("pts.policy.cond.comment.before")} {cell("commentDailyMax", "")} {t("pts.policy.cond.comment.after")}</> },
    { key: "reclaim", activity: t("pts.policy.row.reclaim"), points: "reclaimWindowDays", condition: t("pts.policy.cond.reclaim") },
  ];
  return (
    <Panel>
      <h2 className="mb-3 text-lg font-semibold">{t("pts.policy.title")}</h2>
      <table className="w-full text-sm">
        <thead>
          <tr>
            <th scope="col">{t("pts.policy.col.activity")}</th>
            <th scope="col" className="text-right">{t("pts.policy.col.points")}</th>
            <th scope="col">{t("pts.policy.col.condition")}</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.key}>
              <td className="font-medium">{row.activity}</td>
              <td className="text-right">{cell(row.points, "")}</td>
              <td className="text-dim">{row.condition}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="mt-3 flex flex-wrap items-center gap-2 text-sm text-dim">
        {t("pts.policy.footer.expiry.before")} {cell("expiryMonths", "")} {t("pts.policy.footer.expiry.after")} ·{" "}
        {cell("minUsePoints", "")} {t("pts.policy.footer.minUse")}
      </p>
      {save.isSuccess ? <span role="status" className="text-sm text-dim">{t("pts.policy.saved")}</span> : null}
      {save.isError ? <p role="alert" className="mt-2 text-sm text-danger">{errorMessage(save.error)}</p> : null}
    </Panel>
  );
}
