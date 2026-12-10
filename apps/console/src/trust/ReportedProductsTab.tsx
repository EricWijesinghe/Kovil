import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { localDay } from "../ops/productDeleteRules";
import { DeleteProductButton } from "../ops/DeleteProductButton";
import { Button, Failed, Loading, Muted } from "../ui/primitives";
import { groupOpenProductReports, type ProductReportGroup } from "./trustRules";
import { trustApi } from "./trustApi";

/** Open product reports; shared by the tab and its count on the products screen. */
export const reportedProductsQuery = { queryKey: ["trust-reports"], queryFn: () => trustApi.reports() } as const;

/** "Reported products" tab of the products screen: open product reports, grouped per product. */
export function ReportedProductsTab() {
  const q = useQuery(reportedProductsQuery);
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const groups = groupOpenProductReports(q.data);
  if (groups.length === 0) return <Muted>{t("review.reportedEmpty")}</Muted>;
  return (
    <div className="overflow-x-auto rounded-xl border border-hairline bg-white">
      <table className="w-full text-sm">
        <thead className="bg-black/[0.03] text-left text-dim">
          <tr>
            <th scope="col" className="px-4 py-3 font-medium">{t("review.reportedAt")}</th>
            <th scope="col" className="px-4 py-3 font-medium">{t("review.product")}</th>
            <th scope="col" className="px-4 py-3 font-medium">{t("review.seller")}</th>
            <th scope="col" className="px-4 py-3 font-medium">{t("review.reasons")}</th>
            <th scope="col" className="px-4 py-3 text-right font-medium">{t("review.reportCount")}</th>
            <th scope="col" className="px-4 py-3"><span className="sr-only">{t("review.decide")}</span></th>
          </tr>
        </thead>
        <tbody>
          {groups.map((g) => (
            <ReportedProductRow key={g.targetPublicId} group={g} />
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** Keep clears the open reports (DISMISS); delete opens the audited takedown modal. */
function ReportedProductRow({ group }: { group: ProductReportGroup }) {
  const qc = useQueryClient();
  const product = useQuery({ queryKey: ["review", group.targetPublicId], queryFn: () => api.reviewDetail(group.targetPublicId) });
  const keep = useMutation({
    mutationFn: async () => {
      for (const id of group.reportIds) await trustApi.decideReport(id, { decision: "DISMISS" });
    },
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: ["trust-reports"] });
      await qc.invalidateQueries({ queryKey: ["kpis"] });
    },
  });
  const p = product.data;
  const title = p?.title ?? (product.isError ? t("review.loadFailed") : group.targetPublicId.slice(0, 8));
  const seller = p?.shopName ?? "—";
  return (
    <tr className="border-t border-hairline align-middle">
      <td className="px-4 py-3 tabular-nums">{localDay(new Date(group.firstReportedAt))}</td>
      <td className="px-4 py-3">
        <div className="flex items-center gap-3">
          {p?.images[0] ? <img src={p.images[0]} alt="" loading="lazy" className="size-12 rounded object-cover" /> : <span className="size-12 rounded bg-black/[0.05]" />}
          <span>{title}</span>
        </div>
      </td>
      <td className="px-4 py-3">{seller}</td>
      <td className="px-4 py-3">{group.reasons.map((r) => t(`trust.reasonCode.${r}`)).join(", ")}</td>
      <td className="px-4 py-3 text-right tabular-nums">{group.reportIds.length}</td>
      <td className="px-4 py-3">
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="ghost" className="h-8 px-3" disabled={keep.isPending} onClick={() => keep.mutate()}>{t("review.keep")}</Button>
          <DeleteProductButton className="h-8 px-3" productId={group.targetPublicId} title={p?.title} seller={p?.shopName} />
        </div>
        {keep.isError ? <Failed message={errorMessage(keep.error)} retryLabel={t("c.retry")} onRetry={() => keep.reset()} /> : null}
      </td>
    </tr>
  );
}
