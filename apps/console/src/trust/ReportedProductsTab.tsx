import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { localDay, PRODUCT_TAKEDOWN_REASONS, type ProductTakedownReason } from "../ops/productDeleteRules";
import { Button, Failed, Loading, Muted, TextArea } from "../ui/primitives";
import { canRemoveProduct, groupOpenProductReports, type ProductReportGroup } from "./trustRules";
import { trustApi } from "./trustApi";

/** "Reported products" tab of the products screen: open product reports, grouped per product. */
export function ReportedProductsTab() {
  const q = useQuery({ queryKey: ["trust-reports"], queryFn: () => trustApi.reports() });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const groups = groupOpenProductReports(q.data);
  if (groups.length === 0) return <Muted>{t("review.reportedEmpty")}</Muted>;
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-sm">
        <thead>
          <tr className="text-left text-dim">
            <th scope="col">{t("review.reportedAt")}</th>
            <th scope="col">{t("review.product")}</th>
            <th scope="col">{t("review.seller")}</th>
            <th scope="col">{t("review.reasons")}</th>
            <th scope="col" className="text-right">{t("review.reportCount")}</th>
            <th scope="col">{t("review.decide")}</th>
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

function ReportedProductRow({ group }: { group: ProductReportGroup }) {
  const qc = useQueryClient();
  const [takedownReason, setTakedownReason] = useState<ProductTakedownReason | "">("");
  const [note, setNote] = useState("");
  const product = useQuery({ queryKey: ["review", group.targetPublicId], queryFn: () => api.reviewDetail(group.targetPublicId) });
  const decide = useMutation({
    mutationFn: async (action: "keep" | "remove") => {
      for (const id of group.reportIds) {
        if (action === "keep") await trustApi.decideReport(id, { decision: "DISMISS" });
        else await trustApi.decideReport(id, { decision: "ACTION", kind: "LISTING_REMOVAL", reason: note.trim(), takedownReason });
      }
    },
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: ["trust-reports"] });
      await qc.invalidateQueries({ queryKey: ["review"] });
      await qc.invalidateQueries({ queryKey: ["kpis"] });
    },
  });
  const p = product.data;
  return (
    <tr className="align-top">
      <td className="tabular-nums">{localDay(new Date(group.firstReportedAt))}</td>
      <td>
        <div className="flex items-center gap-2">
          {p?.images[0] ? <img src={p.images[0]} alt="" loading="lazy" className="size-12 rounded object-cover" /> : null}
          <span>{p?.title ?? (product.isError ? t("review.loadFailed") : group.targetPublicId.slice(0, 8))}</span>
        </div>
      </td>
      <td>{p?.shopName ?? ""}</td>
      <td>{group.reasons.map((r) => t(`trust.reasonCode.${r}`)).join(", ")}</td>
      <td className="text-right tabular-nums">{group.reportIds.length}</td>
      <td>
        <div className="flex flex-col gap-2">
          <select aria-label={t("review.takedownReason")} value={takedownReason} onChange={(e) => setTakedownReason(e.target.value as ProductTakedownReason | "")} className="rounded bg-black/[0.05] p-2">
            <option value="">—</option>
            {PRODUCT_TAKEDOWN_REASONS.map((r) => <option key={r} value={r}>{t(`productDelete.reasons.${r}`)}</option>)}
          </select>
          <TextArea label={t("review.note")} maxLength={500} value={note} onChange={(e) => setNote(e.target.value)} />
          <div className="flex flex-wrap gap-2">
            <Button variant="ghost" disabled={decide.isPending} onClick={() => decide.mutate("keep")}>{t("review.keep")}</Button>
            <Button variant="danger" disabled={decide.isPending || !canRemoveProduct(takedownReason, note)} onClick={() => decide.mutate("remove")}>
              {t("review.remove")}
            </Button>
          </div>
          {decide.isError ? <Failed message={errorMessage(decide.error)} retryLabel={t("c.retry")} onRetry={() => decide.reset()} /> : null}
        </div>
      </td>
    </tr>
  );
}
