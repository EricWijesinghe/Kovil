import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { Segmented } from "../ui/Segmented";
import { StatCard } from "../ui/StatCard";
import { getSalesKpis } from "./settlementApi";
import { SettlementTabs } from "./SettlementTabs";
import { barHeights, bucketSeries, formatKrw, salesWindow, toIsoDate, type Granularity } from "./settlementRules";

const GRANULARITY_OPTIONS: readonly { readonly value: Granularity; readonly label: string }[] = [
  { value: "day", label: "일" },
  { value: "week", label: "주" },
  { value: "month", label: "월" },
];

export function SalesScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const [granularity, setGranularity] = useState<Granularity>("day");
  const range = salesWindow(granularity, toIsoDate(new Date()));
  const kpis = useQuery({
    queryKey: ["seller", "sales", session?.me.id, range.from, range.to],
    queryFn: () => getSalesKpis(session!, range.from, range.to),
    enabled: session !== null,
  });

  const data = kpis.data;
  const buckets = bucketSeries(data?.daily ?? [], granularity, range);
  const heights = barHeights(buckets);
  const hasSales = data !== undefined && data.orders > 0;
  const aov = data !== undefined && data.orders > 0 ? formatKrw(Math.round(data.gmvKrw / data.orders)) : null;
  const conversion = data?.conversionRate ?? null;

  return (
    <PageFrame title={t("settlement.title")}>
      <SettlementTabs active="sales" />
      <div className="mb-3.5 flex items-center justify-between gap-3">
        <Segmented label={t("sales.granularity")} options={GRANULARITY_OPTIONS} value={granularity} onChange={setGranularity} />
        <span className="text-[13px] text-dim">{t("sales.window", { from: range.from, to: range.to })}</span>
      </div>

      {kpis.isError && (
        <div role="alert" className="mb-3.5 flex items-center gap-3 text-sm text-red-600">
          {t("sales.loadError")}
          <Button variant="outline" size="sm" onClick={() => void kpis.refetch()}>
            {t("sales.retry")}
          </Button>
        </div>
      )}

      <div className="mb-4 grid grid-cols-[repeat(auto-fit,minmax(170px,1fr))] gap-2.5">
        <StatCard label={t("sales.kpi.gmv")} value={data ? formatKrw(data.gmvKrw) : "—"} />
        <StatCard label={t("sales.kpi.orders")} value={data ? `${data.orders}` : "—"} note={aov === null ? undefined : t("sales.kpi.aov", { value: aov })} />
        <StatCard
          label={t("sales.kpi.views")}
          value={data ? `${data.productViews}` : "—"}
          note={conversion === null ? undefined : t("sales.kpi.conversion", { value: (conversion * 100).toFixed(1) })}
        />
      </div>

      <Panel title={t("sales.chartTitle")}>
        {kpis.isPending && <p className="text-sm text-dim">{t("sales.loading")}</p>}
        {!kpis.isPending && !kpis.isError && !hasSales && <p className="text-sm text-dim">{t("sales.empty")}</p>}
        {!kpis.isPending && !kpis.isError && hasSales && (
          <div className="flex h-[220px] items-end gap-1.5 pt-2.5" role="img" aria-label={t("sales.chartTitle")}>
            {buckets.map((b, i) => (
              <div key={b.key} className="flex h-full min-w-0 flex-1 flex-col items-center justify-end gap-1">
                <i
                  title={`${b.key} · ${formatKrw(b.gmvKrw)}`}
                  style={{ height: `${heights[i]}%` }}
                  className={`block w-full rounded-t-[3px] ${i === buckets.length - 1 ? "bg-[#FF3E8A]" : "bg-ink"}`}
                />
                <small className="text-[11px] text-[#999999]">{granularity === "month" ? b.key : b.key.slice(5)}</small>
              </div>
            ))}
          </div>
        )}
        <p className="mt-3 text-xs text-dim">{t("sales.footnote")}</p>
      </Panel>
    </PageFrame>
  );
}
