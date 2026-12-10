import type { AdminDashboard } from "../api/types";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Panel } from "../ui/primitives";

type Commerce = AdminDashboard["commerce"];

/** Prototype a-dash .pcols: 14-day paid sales and new customers, one bar per KST day. */
export function CommerceCharts({ commerce }: { commerce: Commerce }) {
  const salesTotal = commerce.sales.reduce((sum, d) => sum + d.totalKrw, 0);
  const signupTotal = commerce.signups.reduce((sum, d) => sum + d.newCustomers, 0);
  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <Panel className="flex flex-col gap-2">
        <h2 className="text-sm font-medium text-dim">{t("dash.sales.title")}</h2>
        <b className="text-[28px] leading-[1.2] font-bold tabular-nums">{formatKrw(salesTotal)}</b>
        <small className="text-xs text-faint">
          {t("dash.sales.split", { overseas: commerce.overseasCardPct, domestic: commerce.domesticCardPct, transfer: commerce.transferPct })}
        </small>
        <Bars label={t("dash.sales.title")} values={commerce.sales.map((d) => ({ date: d.date, value: d.totalKrw }))} />
      </Panel>
      <Panel className="flex flex-col gap-2">
        <h2 className="text-sm font-medium text-dim">{t("dash.signups.title")}</h2>
        <b className="text-[28px] leading-[1.2] font-bold tabular-nums">{t("dash.signups.count", { count: signupTotal.toLocaleString() })}</b>
        <small className="text-xs text-faint">
          {t("dash.signups.funnel", { survey: commerce.surveyCompletePct, purchase: commerce.firstPurchasePct })}
        </small>
        <Bars label={t("dash.signups.title")} values={commerce.signups.map((d) => ({ date: d.date, value: d.newCustomers }))} />
      </Panel>
    </div>
  );
}

/** Plain CSS bars scaled to the window maximum; no chart library, no gradients. */
function Bars({ label, values }: { label: string; values: { date: string; value: number }[] }) {
  const max = Math.max(1, ...values.map((v) => v.value));
  return (
    <div role="img" aria-label={label} className="mt-2 flex h-40 items-end gap-1.5">
      {values.map((v) => (
        <span key={v.date} title={`${v.date}: ${v.value.toLocaleString()}`} className="flex-1 rounded-sm bg-ink"
          style={{ height: `${Math.max(2, (v.value / max) * 100)}%` }} />
      ))}
    </div>
  );
}
