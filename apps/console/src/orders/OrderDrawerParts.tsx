import { formatDateTime } from "../i18n/format";
import { t } from "../i18n/useT";
import { timelineNewestFirst } from "./orderDrawerRules";

/** Status moments, newest first; the current step (first) is highlighted. */
export function OrderTimeline({ history }: { history: readonly { status: string; at: string }[] }) {
  const steps = timelineNewestFirst(history);
  if (steps.length === 0) return <p className="text-sm text-dim">{t("ao.detail.noHistory")}</p>;
  return (
    <ol className="flex flex-col gap-3 border-l border-hairline pl-4 text-sm">
      {steps.map((step, index) => (
        <li key={`${step.status}-${step.at}`} className={`relative ${index === 0 ? "font-semibold text-ink" : "text-dim"}`}>
          <span aria-hidden="true" className={`absolute -left-[21px] top-1.5 h-2.5 w-2.5 rounded-full ${index === 0 ? "bg-ink" : "bg-hairline"}`} />
          <span className="block">{t(`order.status.${step.status}`)}</span>
          <span className="block tabular-nums text-faint">{formatDateTime(step.at)}</span>
        </li>
      ))}
    </ol>
  );
}

export function Kv({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-dim">{label}</dt>
      <dd className="tabular-nums">{value}</dd>
    </div>
  );
}
