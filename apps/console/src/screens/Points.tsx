import { useEffect, useState, type FormEvent } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { client } from "../api/instance";
import { createPointsApi, type PointsPolicy } from "../api/points";
import { errorMessage } from "../api/errors";
import { hasPermission } from "../api/permissions";
import { usePermissions } from "../auth/usePermissions";
import { Gate } from "../ui/Gate";
import { Button, Failed, Field, Loading, PageTitle, Panel } from "../ui/primitives";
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
export function PointsScreen() {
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
      <PageTitle>{t("pts.title")}</PageTitle>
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
  const onSubmit = (e: FormEvent) => {
    e.preventDefault();
    save.mutate(Object.fromEntries(POLICY_FIELDS.map((f) => [f, Number(draft[f])])) as unknown as PointsPolicy);
  };
  return (
    <Panel>
      <h2 className="mb-3 text-lg font-semibold">{t("pts.policy.title")}</h2>
      <form className="grid gap-3 sm:grid-cols-3" onSubmit={onSubmit}>
        {POLICY_FIELDS.map((f) => (
          <Field
            key={f}
            label={t(`pts.policy.${f}`)}
            inputMode="numeric"
            disabled={!canWrite}
            value={draft[f]}
            onChange={(e) => setDraft({ ...draft, [f]: e.target.value })}
          />
        ))}
        <div className="flex items-end gap-2">
          {canWrite ? <Button type="submit" disabled={save.isPending}>{t("pts.policy.save")}</Button> : null}
          {save.isSuccess ? <span role="status" className="text-sm text-dim">{t("pts.policy.saved")}</span> : null}
        </div>
      </form>
      {save.isError ? <p role="alert" className="mt-2 text-sm text-danger">{errorMessage(save.error)}</p> : null}
    </Panel>
  );
}
