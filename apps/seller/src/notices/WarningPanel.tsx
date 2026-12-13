import { useT } from "../i18n";
import { StatusDot } from "../ui/StatusDot";
import type { SellerNotices } from "./noticesApi";
import { warningMeter } from "./noticesRules";

/** 경고 내역: cumulative meter against the exposure-block threshold, then the warning history. */
export function WarningPanel({ data }: { readonly data: SellerNotices }) {
  const { t } = useT();
  const meter = warningMeter(data.warningCount, data.exposureBlockThreshold);

  return (
    <div>
      <div className="mb-4">
        <b className="text-[28px]">
          {meter.count} / {meter.threshold}
        </b>
        <span className="block text-xs text-[#888888]">{t("notices.meterNote", { threshold: meter.threshold, remaining: meter.remaining })}</span>
        <div className="mt-2 mb-3.5 h-2 overflow-hidden rounded-lg bg-[#eeeeee]" role="meter" aria-valuemin={0} aria-valuemax={meter.threshold} aria-valuenow={meter.count}>
          <em className="block h-full bg-[#F79009]" style={{ width: `${meter.percent}%` }} />
        </div>
      </div>
      {data.warnings.length === 0 ? (
        <p className="text-sm text-dim">{t("notices.warningsEmpty")}</p>
      ) : (
        <table className="w-full border-collapse text-left text-sm">
          <thead>
            <tr>
              <th className="font-semibold">{t("notices.colDate")}</th>
              <th className="font-semibold">{t("notices.colReason")}</th>
              <th className="font-semibold">{t("notices.colState")}</th>
            </tr>
          </thead>
          <tbody>
            {data.warnings.map((w) => (
              <tr key={w.id} className="border-t border-[#f4f4f5]">
                <td className="py-2 whitespace-nowrap tabular-nums">{w.createdAt.slice(0, 10)}</td>
                <td>{w.reason}</td>
                <td className="whitespace-nowrap">
                  <StatusDot tone={w.status === "ACTIVE" ? "amber" : "grey"}>{t(w.status === "ACTIVE" ? "notices.stateActive" : "notices.stateLifted")}</StatusDot>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
