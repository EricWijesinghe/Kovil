import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { sellersToPay } from "../payouts/payoutRules";
import { Button, EmptyState, Failed, Loading } from "../ui/primitives";

/** Per-seller week for the payout run. Requesting payouts proposes a batch; staff approve it on Payouts. */
export function WeeklySellerTable({ date }: { date: string | undefined }) {
  const qc = useQueryClient();
  const q = useQuery({ queryKey: ["weekly-sellers", date], queryFn: () => api.weeklySellers(date) });
  const propose = useMutation({
    mutationFn: () => api.proposePayoutBatch(),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["payouts"] }),
  });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const lines = q.data;
  if (lines.length === 0) return <EmptyState label={t("fin.sellers.empty")} />;
  const payable = sellersToPay(lines);
  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center gap-2">
        <Button disabled={payable === 0 || propose.isPending} onClick={() => propose.mutate()}>
          {t("fin.sellers.propose", { count: payable })}
        </Button>
        {propose.isSuccess ? <p role="status" className="text-sm">{t("fin.sellers.proposed", { count: propose.data.proposed })}</p> : null}
        {propose.isError ? <Failed message={errorMessage(propose.error)} retryLabel={t("c.retry")} onRetry={() => propose.reset()} /> : null}
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-sm tabular-nums">
          <thead>
            <tr className="text-left text-dim">
              <th className="p-2">{t("fin.sellers.seller")}</th>
              <th className="p-2">{t("fin.sellers.orders")}</th>
              <th className="p-2">{t("fin.sellers.gross")}</th>
              <th className="p-2">{t("fin.sellers.commission")}</th>
              <th className="p-2">{t("fin.sellers.pgFee")}</th>
              <th className="p-2">{t("fin.sellers.held")}</th>
              <th className="p-2">{t("fin.sellers.payout")}</th>
            </tr>
          </thead>
          <tbody>
            {lines.map((l) => (
              <tr key={l.sellerId} className="border-t border-black/10">
                <td className="p-2">#{l.sellerId}</td>
                <td className="p-2">{l.orders}</td>
                <td className="p-2">{formatKrw(l.grossKrw)}</td>
                <td className="p-2">{formatKrw(l.commissionKrw)}</td>
                <td className="p-2">{formatKrw(l.pgFeeKrw)}</td>
                <td className="p-2">{formatKrw(l.heldKrw)}</td>
                <td className="p-2">{formatKrw(l.payoutKrw)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
