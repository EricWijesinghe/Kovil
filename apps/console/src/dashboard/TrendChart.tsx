import { t } from "../i18n/useT";
import { TREND_SERIES, seriesPoints, trendMax, type TrendKey, type TrendPoint } from "./trendGeometry";

const WIDTH = 640;
const HEIGHT = 200;
const PAD = 12;

/** Tailwind text colour per series, paired with a legend label so colour is never the only cue. */
const SERIES_CLASS: Record<TrendKey, string> = {
  delayedReplyChats: "text-danger",
  helpRequests: "text-trust-text",
  reportedPosts: "text-ink",
  sellerApplications: "text-success",
};

const SERIES_LABEL: Record<TrendKey, () => string> = {
  delayedReplyChats: () => t("dash.kpi.delayedReplyChats"),
  helpRequests: () => t("dash.kpi.helpRequests"),
  reportedPosts: () => t("dash.kpi.reportedPosts"),
  sellerApplications: () => t("dash.kpi.sellerApplications"),
};

/** 14-day line chart, one polyline per series. Pure geometry lives in trendGeometry.ts. */
export function TrendChart({ trend }: { trend: readonly TrendPoint[] }) {
  const max = trendMax(trend);
  const first = trend[0]?.date;
  const last = trend[trend.length - 1]?.date;
  return (
    <figure className="flex flex-col gap-3">
      <svg role="img" aria-label={t("dash.trend.aria")} viewBox={`0 0 ${WIDTH} ${HEIGHT}`} className="h-56 w-full">
        {TREND_SERIES.map((key) => (
          <polyline
            key={key}
            points={seriesPoints(trend.map((p) => p[key]), max, WIDTH, HEIGHT, PAD)}
            fill="none"
            stroke="currentColor"
            strokeWidth={2}
            strokeLinejoin="round"
            className={SERIES_CLASS[key]}
          />
        ))}
      </svg>
      <figcaption className="flex flex-wrap items-center justify-between gap-3 text-xs text-dim">
        <span className="tabular-nums">{first ?? ""} – {last ?? ""}</span>
        <ul className="flex flex-wrap gap-3">
          {TREND_SERIES.map((key) => (
            <li key={key} className="flex items-center gap-1.5">
              <span aria-hidden="true" className={`inline-block h-0.5 w-4 bg-current ${SERIES_CLASS[key]}`} />
              {SERIES_LABEL[key]()}
            </li>
          ))}
        </ul>
      </figcaption>
    </figure>
  );
}
