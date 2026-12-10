import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { WeeklySellerRow, WeeklyStatement } from "../api/types";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Button, EmptyState, Failed, Loading, PageTitle, Panel } from "../ui/primitives";
import { FinanceTabs, type FinanceTab } from "./FinanceTabs";
import { canProposeWeeklyPayout, recentWeekStarts, statementIsEmpty } from "./financeRules";

const WEEK_OPTIONS = 8;
const CELL = "px-3 py-2.5 text-sm tabular-nums";

export function SettlementScreen() {
  return <Gate min="ADMIN">{() => <SettlementView />}</Gate>;
}

function SettlementView() {
  const navigate = useNavigate();
  const select = (next: FinanceTab) => {
    if (next === "settlement") return;
    void navigate({ to: "/finance", search: next === "discretionary" ? { tab: "discretionary" } : {} });
  };
  return (
    <>
      <PageTitle>{t("finance.pageTitle")}</PageTitle>
      <FinanceTabs active="settlement" onSelect={select} />
      <WeeklySettlementPanel />
    </>
  );
}

/** A-19: the week's settlement. Totals and per-seller rows are read-only; the payout goes through the proposal action. */
export function WeeklySettlementPanel() {
  const qc = useQueryClient();
  const [weekStart, setWeekStart] = useState(() => recentWeekStarts(new Date(), WEEK_OPTIONS)[0] ?? "");
  const weeks = recentWeekStarts(new Date(), WEEK_OPTIONS);
  const q = useQuery({ queryKey: ["weekly-statement", weekStart], queryFn: () => api.weeklyStatement(weekStart), enabled: weekStart !== "" });
  const save = useMutation({
    mutationFn: (d: string) => api.saveWeeklyStatement(d),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["weekly-statement"] }),
  });
  const sellers = useQuery({ queryKey: ["weekly-sellers", weekStart], queryFn: () => api.weeklySellers(weekStart), enabled: weekStart !== "" });
  const payout = useMutation({
    mutationFn: (start: string) => api.proposeWeeklyPayout(start),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["weekly-statement"] }),
  });
  const s: WeeklyStatement | undefined = q.data;
  return (
    <>
      <div className="mb-3 flex flex-wrap items-center gap-2">
        <select aria-label={t("finance.settle.period")} value={weekStart} onChange={(e) => setWeekStart(e.target.value)}
          className="h-10 rounded-[10px] border border-[#cccccc] bg-white px-3 text-sm">
          {weeks.map((w) => <option key={w} value={w}>{t("finance.settle.weekOption", { start: w })}</option>)}
        </select>
        <span className="flex-1" />
        {s && !s.persisted ? (
          <Button variant="ghost" disabled={save.isPending} onClick={() => save.mutate(s.weekStart)}>{t("finance.settle.create")}</Button>
        ) : null}
        {s && canProposeWeeklyPayout(s) ? (
          <Button disabled={payout.isPending || sellers.isPending} onClick={() => payout.mutate(s.weekStart)}>
            {sellers.data ? t("finance.settle.payCount", { count: sellers.data.sellerCount }) : t("finance.settle.pay")}
          </Button>
        ) : null}
      </div>
      {q.isFetching ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {s && statementIsEmpty(s) ? <EmptyState label={t("fin.statement.empty")} /> : null}
      {s && !statementIsEmpty(s) ? <SettlementTable s={s} sellers={sellers.data?.sellers ?? []} /> : null}
      {payout.isSuccess ? <p role="status" className="mt-2 text-sm">{t("fin.statement.proposed", { count: payout.data.proposed })}</p> : null}
      {save.isError ? <Failed message={errorMessage(save.error)} retryLabel={t("c.retry")} onRetry={() => save.reset()} /> : null}
      {payout.isError ? <Failed message={errorMessage(payout.error)} retryLabel={t("c.retry")} onRetry={() => payout.reset()} /> : null}
      <p className="mt-3 text-xs text-dim">{t("finance.settle.footnote")}</p>
    </>
  );
}

/** Fees are shown negative. The hold column is not in the weekly payload, so it shows "—". */
function SettlementTable({ s, sellers }: { s: WeeklyStatement; sellers: WeeklySellerRow[] }) {
  return (
    <Panel className="overflow-x-auto p-0">
      <table className="w-full border-collapse text-left">
        <thead className="text-xs text-dim">
          <tr>
            <th className={CELL}>{t("finance.settle.col.seller")}</th>
            <th className={`${CELL} text-right`}>{t("finance.settle.col.count")}</th>
            <th className={`${CELL} text-right`}>{t("finance.settle.col.sales")}</th>
            <th className={`${CELL} text-right`}>{t("finance.settle.col.salesFee")}</th>
            <th className={`${CELL} text-right`}>{t("finance.settle.col.paymentFee")}</th>
            <th className={`${CELL} text-right`}>{t("finance.settle.col.hold")}</th>
            <th className={`${CELL} text-right`}>{t("finance.settle.col.payout")}</th>
          </tr>
        </thead>
        <tbody>
          <tr className="border-t border-black/10">
            <td className={CELL}>{t("finance.settle.allSellers")}</td>
            <td className={`${CELL} text-right`}>—</td>
            <td className={`${CELL} text-right`}>{formatKrw(s.paymentKrw)}</td>
            <td className={`${CELL} text-right`}>−{formatKrw(s.salesCommissionKrw)}</td>
            <td className={`${CELL} text-right`}>−{formatKrw(s.paymentCommissionKrw)}</td>
            <td className={`${CELL} text-right`}>—</td>
            <td className={`${CELL} text-right text-action-text`}>{formatKrw(s.sellerPayableKrw)}</td>
          </tr>
          {sellers.map((r) => (
            <tr key={r.sellerId} className="border-t border-black/5">
              <td className={CELL}>#{r.sellerId}</td>
              <td className={`${CELL} text-right`}>{r.lineCount.toLocaleString()}</td>
              <td className={`${CELL} text-right`}>{formatKrw(r.grossKrw)}</td>
              <td className={`${CELL} text-right`}>−{formatKrw(r.commissionKrw)}</td>
              <td className={`${CELL} text-right`}>−{formatKrw(r.pgFeeKrw)}</td>
              <td className={`${CELL} text-right`}>—</td>
              <td className={`${CELL} text-right text-action-text`}>{formatKrw(r.payableKrw)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </Panel>
  );
}
