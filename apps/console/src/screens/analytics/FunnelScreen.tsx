import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { createAnalyticsApi, type FunnelReport, type FunnelStep } from "../../api/analytics";
import { createApiClient } from "../../api/client";
import { errorMessage } from "../../api/errors";
import { env } from "../../api/instance";
import { barHeights, percentLabel, stepRate } from "../../analytics/funnelRules";
import { formatKrw } from "../../i18n/format";
import { t } from "../../i18n/useT";
import { Gate } from "../../ui/Gate";
import { Failed, Loading, Muted, PageTitle, Panel } from "../../ui/primitives";

const analyticsApi = createAnalyticsApi(createApiClient(env, navigator.language));
const CHART_H = 160;
const BAR_W = 64;
const GAP = 40;

export function FunnelScreen() {
  return <Gate min="STAFF">{() => <FunnelView />}</Gate>;
}

function FunnelView() {
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const report = useQuery({
    queryKey: ["analytics-funnel", from, to],
    queryFn: () => analyticsApi.funnel(from || undefined, to || undefined),
  });

  return (
    <>
      <PageTitle>{t("an.title")}</PageTitle>
      <div className="mb-4 flex flex-wrap gap-3">
        <label className="flex flex-col text-sm">
          {t("an.from")}
          <input type="date" aria-label={t("an.from")} value={from} onChange={(e) => setFrom(e.target.value)} className="rounded bg-white/10 p-2" />
        </label>
        <label className="flex flex-col text-sm">
          {t("an.to")}
          <input type="date" aria-label={t("an.to")} value={to} onChange={(e) => setTo(e.target.value)} className="rounded bg-white/10 p-2" />
        </label>
      </div>
      {report.isPending ? <Loading label={t("c.loading")} /> : null}
      {report.isError ? <Failed message={errorMessage(report.error)} retryLabel={t("c.retry")} onRetry={() => void report.refetch()} /> : null}
      {report.data ? <ReportBody report={report.data} /> : null}
    </>
  );
}

function ReportBody({ report }: { report: FunnelReport }) {
  return (
    <div className="flex flex-col gap-4">
      <Panel>
        <h2 className="mb-2 text-sm font-medium">{t("an.sessionsByStep")}</h2>
        <FunnelChart steps={report.steps} />
        <table className="mt-3 w-full text-sm">
          <thead>
            <tr className="text-left text-white/[0.74]">
              <th>{t("an.step")}</th>
              <th className="text-right">{t("an.events")}</th>
              <th className="text-right">{t("an.sessions")}</th>
              <th className="text-right">{t("an.rate")}</th>
            </tr>
          </thead>
          <tbody>
            {report.steps.map((s, i) => (
              <tr key={s.eventType}>
                <td>{t(`an.stepName.${s.eventType}`)}</td>
                <td className="text-right">{s.events}</td>
                <td className="text-right">{s.sessions}</td>
                <td className="text-right">{percentLabel(stepRate(report.steps, i))}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Panel>
      <Panel>
        <h2 className="mb-2 text-sm font-medium">{t("an.ops")}</h2>
        {report.ops.length === 0 ? <Muted>{t("an.empty")}</Muted> : null}
        <table className="w-full text-sm">
          <tbody>
            {report.ops.map((d) => (
              <tr key={d.day}>
                <td>{d.day}</td>
                <td className="text-right">{d.placed}</td>
                <td className="text-right">{d.paid}</td>
                <td className="text-right">{d.cancelled}</td>
                <td className="text-right">{formatKrw(d.paidGmvKrw)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Panel>
    </div>
  );
}

/** Plain SVG bars; no chart library. Heights come from funnelRules so the math is unit tested. */
function FunnelChart({ steps }: { steps: FunnelStep[] }) {
  const heights = barHeights(steps, CHART_H);
  const width = steps.length * (BAR_W + GAP);
  return (
    <svg role="img" aria-label={t("an.sessionsByStep")} viewBox={`0 0 ${width} ${CHART_H + 24}`} className="w-full max-w-xl">
      {steps.map((s, i) => {
        const x = i * (BAR_W + GAP) + GAP / 2;
        const h = heights[i] ?? 0;
        return (
          <g key={s.eventType}>
            <rect x={x} y={CHART_H - h} width={BAR_W} height={h} rx={4} className="fill-current text-sky-400" />
            <text x={x + BAR_W / 2} y={CHART_H + 16} textAnchor="middle" className="fill-current text-xs text-white/[0.74]">
              {s.sessions}
            </text>
          </g>
        );
      })}
    </svg>
  );
}
