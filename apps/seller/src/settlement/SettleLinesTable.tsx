import { useT } from "../i18n";
import { statusKey } from "../todayRules";
import type { SettlementLine } from "./settlementApi";
import { formatKrw, formatRateBp, netLinePayable } from "./settlementRules";

/** 주문별 수수료: one row per seller order. Rates are the snapshot taken at order time. */
export function SettleLinesTable({ lines }: { readonly lines: readonly SettlementLine[] }) {
  const { t } = useT();
  if (lines.length === 0) return <p className="text-sm text-dim">{t("settle.linesEmpty")}</p>;

  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[720px] border-collapse text-left text-sm">
        <thead>
          <tr className="border-b border-rule text-[13px] text-[#666666]">
            <th className="py-2 font-semibold">{t("settle.colOrder")}</th>
            <th className="font-semibold">{t("settle.colDate")}</th>
            <th className="font-semibold">{t("settle.colStatus")}</th>
            <th className="text-right font-semibold">{t("settle.colGross")}</th>
            <th className="text-right font-semibold">{t("settle.colCommission")}</th>
            <th className="text-right font-semibold">{t("settle.colPgFee")}</th>
            <th className="text-right font-semibold">{t("settle.colNet")}</th>
          </tr>
        </thead>
        <tbody>
          {lines.map((l) => (
            <tr key={l.sellerOrderId} className="border-b border-[#f4f4f5]">
              <td className="py-2.5 whitespace-nowrap tabular-nums">{l.orderId.slice(0, 8)}</td>
              <td className="whitespace-nowrap tabular-nums">{l.createdAt.slice(0, 10)}</td>
              <td className="whitespace-nowrap">{t(`status.${statusKey(l.status)}`)}</td>
              <td className="text-right tabular-nums">{formatKrw(l.grossKrw)}</td>
              <td className="text-right tabular-nums">
                −{formatKrw(l.commissionKrw)} <small className="text-[#888888]">({formatRateBp(l.commissionRateBp)}%)</small>
              </td>
              <td className="text-right tabular-nums">
                −{formatKrw(l.pgFeeKrw)} <small className="text-[#888888]">({formatRateBp(l.pgFeeRateBp)}%)</small>
              </td>
              <td className="text-right font-bold tabular-nums">{formatKrw(netLinePayable(l.payableKrw, l.refundedPayableKrw))}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
