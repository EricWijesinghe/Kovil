import { useState } from "react";
import { useMutation, useQuery } from "@tanstack/react-query";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { Segmented } from "../ui/Segmented";
import { StatCard } from "../ui/StatCard";
import { StatusDot } from "../ui/StatusDot";
import { downloadStatementCsv, getSellerBalance, getSellerPayouts, getSettlementStatement } from "./settlementApi";
import { SettleLinesTable } from "./SettleLinesTable";
import { SettlementTabs } from "./SettlementTabs";
import { formatKrw, payoutLabel, rangeEndingOn, scheduledKrw, toIsoDate } from "./settlementRules";

type PeriodDays = 30 | 90;

export function SettleScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const [days, setDays] = useState<PeriodDays>(30);
  const range = rangeEndingOn(toIsoDate(new Date()), days);
  const periodOptions: readonly { readonly value: PeriodDays; readonly label: string }[] = [
    { value: 30, label: t("settle.period30") },
    { value: 90, label: t("settle.period90") },
  ];

  const statement = useQuery({
    queryKey: ["seller", "settlement", session?.me.id, range.from, range.to],
    queryFn: () => getSettlementStatement(session!, range.from, range.to),
    enabled: session !== null,
  });
  const balance = useQuery({
    queryKey: ["seller", "balance", session?.me.id],
    queryFn: () => getSellerBalance(session!),
    enabled: session !== null,
  });
  const payouts = useQuery({
    queryKey: ["seller", "payouts", session?.me.id],
    queryFn: () => getSellerPayouts(session!),
    enabled: session !== null,
  });
  const csv = useMutation({
    mutationFn: () => downloadStatementCsv(session!, range.from, range.to),
    onSuccess: (blob) => saveBlob(blob, "seller-settlement.csv"),
  });

  const data = statement.data;
  const failed = statement.isError || balance.isError;

  return (
    <PageFrame title={t("settlement.title")}>
      <SettlementTabs active="settle" />
      <div className="mb-3.5 flex items-center justify-between gap-3">
        <Segmented label={t("settle.period")} options={periodOptions} value={days} onChange={setDays} />
        <Button variant="outline" size="sm" onClick={() => csv.mutate()} disabled={csv.isPending || data === undefined}>
          {t("settle.downloadCsv")}
        </Button>
      </div>

      {failed && (
        <div role="alert" className="mb-3.5 flex items-center gap-3 text-sm text-red-600">
          {t("settle.loadError")}
          <Button variant="outline" size="sm" onClick={() => void statement.refetch()}>
            {t("settle.retry")}
          </Button>
        </div>
      )}
      {csv.isError && (
        <p role="alert" className="mb-3.5 text-sm text-red-600">
          {t("settle.csvError")}
        </p>
      )}

      <div className="mb-4 grid grid-cols-[repeat(auto-fit,minmax(170px,1fr))] gap-2.5">
        <StatCard
          label={t("settle.kpi.scheduled")}
          value={data ? formatKrw(scheduledKrw(data.expectedKrw, data.completedKrw)) : "—"}
          tone="pink"
          note={t("settle.kpi.scheduledNote")}
        />
        <StatCard label={t("settle.kpi.completed")} value={data ? formatKrw(data.completedKrw) : "—"} note={t("settle.kpi.completedNote")} />
        <StatCard label={t("settle.kpi.paidOut")} value={balance.data ? formatKrw(balance.data.paidOutKrw) : "—"} />
      </div>

      <Panel title={t("settle.linesTitle")}>
        {statement.isPending && <p className="text-sm text-dim">{t("settle.loading")}</p>}
        {data !== undefined && <SettleLinesTable lines={data.lines} />}
        <p className="mt-3 text-xs text-dim">{t("settle.footnote")}</p>
      </Panel>

      <Panel title={t("settle.payoutsTitle")}>
        {payouts.isError && <p className="text-sm text-red-600">{t("settle.loadError")}</p>}
        {payouts.data !== undefined && payouts.data.length === 0 && <p className="text-sm text-dim">{t("settle.payoutsEmpty")}</p>}
        {payouts.data !== undefined && payouts.data.length > 0 && (
          <ul className="flex flex-col">
            {payouts.data.map((p) => {
              const label = payoutLabel(p.status);
              return (
                <li key={p.id} className="flex items-center justify-between border-b border-[#f4f4f5] py-2.5 text-sm">
                  <span className="tabular-nums">{p.proposedAt.slice(0, 10)}</span>
                  <span className="font-bold tabular-nums">{formatKrw(p.amountKrw)}</span>
                  <StatusDot tone={label.tone}>{t(label.key)}</StatusDot>
                </li>
              );
            })}
          </ul>
        )}
      </Panel>
    </PageFrame>
  );
}

function saveBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = filename;
  anchor.click();
  URL.revokeObjectURL(url);
}
