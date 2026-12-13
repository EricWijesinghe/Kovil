import { useT } from "../i18n";
import type { RowResult } from "../orderActions";
import { saveSummary, shortId } from "../orderRules";
import { StatusDot } from "../ui/StatusDot";

/** One saved or refused waybill, with what was sent so the table can repeat it. */
export interface SavedRow extends RowResult {
  readonly carrierCode: string;
  readonly trackingNo: string;
}

/**
 * s-invoice-error: "N건을 저장하지 못했어요 / 고친 뒤 다시 저장하세요. 나머지 M건은 배송중으로 바뀌었어요." over a
 * table of every row sent, refused ones with their reason sentence. All saved: one status line.
 */
export function InvoiceSaveReport({
  rows,
  labelOf,
  reasonOf,
}: {
  readonly rows: readonly SavedRow[] | null;
  readonly labelOf: (carrierCode: string) => string;
  readonly reasonOf: (code: string | undefined) => string;
}) {
  const { t } = useT();
  if (rows === null || rows.length === 0) return null;
  const { failed, shipped } = saveSummary(rows);
  if (failed === 0) {
    return (
      <p role="status" className="mb-3 text-sm font-semibold">
        {t("invoice.banner.done", { count: shipped })}
      </p>
    );
  }
  return (
    <div className="mb-3">
      <div role="alert" className="mb-2 rounded-[10px] bg-[#FEF3F2] p-3 text-sm text-[#B42318]">
        <p className="m-0 font-bold">{t("invoice.banner.failedTitle", { count: failed })}</p>
        <p className="m-0 mt-0.5 text-xs">{shipped > 0 ? t("invoice.banner.failedBody", { count: shipped }) : t("invoice.banner.failedBodyNone")}</p>
      </div>
      <table className="w-full border-collapse text-left text-sm">
        <thead>
          <tr className="border-b border-rule text-[13px] text-[#666666]">
            <th className="py-2 font-semibold">{t("orders.colOrderNo")}</th>
            <th className="font-semibold">{t("invoice.colCarrier")}</th>
            <th className="font-semibold">{t("invoice.colTracking")}</th>
            <th className="font-semibold">{t("invoice.colResult")}</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.id} className="border-b border-[#f4f4f5]">
              <td className="py-2 font-mono text-xs" title={r.id}>
                {shortId(r.id)}
              </td>
              <td>{labelOf(r.carrierCode)}</td>
              <td className={r.ok ? "" : "text-[#D92D20]"}>{r.trackingNo}</td>
              <td className="text-xs">{r.ok ? <StatusDot tone="green">{t("invoice.result.shipped")}</StatusDot> : <span className="text-[#D92D20]">{reasonOf(r.code)}</span>}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
