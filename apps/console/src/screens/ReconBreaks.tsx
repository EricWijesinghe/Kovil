import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { client } from "../api/instance";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Failed, Loading, PageTitle, Panel, EmptyState } from "../ui/primitives";

/** Ledger vs Toss settlement mismatches (F08-05). Read-only; resolution is not in this slice. */
export type ReconBreak = {
  id: string;
  businessDay: string;
  kind: string;
  ledgerKrw: number;
  providerKrw: number;
  deltaKrw: number;
  status: "OPEN" | "RESOLVED";
  detectedAt: string;
};

type BreakStatus = ReconBreak["status"];
const STATUSES: BreakStatus[] = ["OPEN", "RESOLVED"];

export function ReconBreaksScreen() {
  return <Gate min="ADMIN">{() => <ReconBreaksView />}</Gate>;
}

function ReconBreaksView() {
  const [status, setStatus] = useState<BreakStatus>("OPEN");
  const q = useQuery({
    queryKey: ["recon-breaks", status],
    queryFn: () => client.get<ReconBreak[]>("/v1/admin/settlement/recon-breaks", { status }),
  });

  return (
    <>
      <PageTitle>{t("recon.title")}</PageTitle>
      <Panel>
        <div className="mb-4 flex gap-2">
          {STATUSES.map((s) => (
            <button
              key={s}
              type="button"
              aria-pressed={s === status}
              onClick={() => setStatus(s)}
              className="rounded-full px-3 py-1 text-sm"
            >
              {t(`recon.status.${s}`)}
            </button>
          ))}
        </div>
        {q.isPending && <Loading label={t("recon.loading")} />}
        {q.isError && <Failed message={t("recon.failed")} retryLabel={t("recon.retry")} onRetry={() => q.refetch()} />}
        {q.data && q.data.length === 0 && <EmptyState label={t("recon.empty")} />}
        {q.data && q.data.length > 0 && <BreakTable rows={q.data} />}
      </Panel>
    </>
  );
}

function BreakTable({ rows }: { rows: ReconBreak[] }) {
  return (
    <table className="w-full text-left text-sm">
      <thead>
        <tr>
          <th>{t("recon.col.day")}</th>
          <th>{t("recon.col.kind")}</th>
          <th className="text-right">{t("recon.col.ledger")}</th>
          <th className="text-right">{t("recon.col.provider")}</th>
          <th className="text-right">{t("recon.col.delta")}</th>
          <th>{t("recon.col.status")}</th>
        </tr>
      </thead>
      <tbody>
        {rows.map((r) => (
          <tr key={r.id}>
            <td>{r.businessDay}</td>
            <td>{r.kind}</td>
            <td className="text-right tabular-nums">{formatKrw(r.ledgerKrw)}</td>
            <td className="text-right tabular-nums">{formatKrw(r.providerKrw)}</td>
            <td className="text-right tabular-nums">{formatKrw(r.deltaKrw)}</td>
            <td>
              <Badge label={r.status} tone={r.status === "OPEN" ? "danger" : "neutral"} />
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
