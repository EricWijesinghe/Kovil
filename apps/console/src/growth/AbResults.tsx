import type { VariantResult } from "../api/ads";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Muted } from "../ui/primitives";
import { variantMetrics, type VariantMetrics } from "./adsRules";

const pct = (v: number | null): string => (v === null ? "—" : `${(v * 100).toFixed(2)}%`);
const krw = (v: number | null): string => (v === null ? "—" : formatKrw(Math.round(v)));

function Row({ m }: { m: VariantMetrics }) {
  return (
    <tr className="border-t border-white/10">
      <th scope="row" className="py-2 text-start font-semibold">{m.variant}</th>
      <td className="py-2 tabular-nums">{m.impressions.toLocaleString()}</td>
      <td className="py-2 tabular-nums">{m.clicks.toLocaleString()}</td>
      <td className="py-2 tabular-nums">{pct(m.ctr)}</td>
      <td className="py-2 tabular-nums">{pct(m.cvr)}</td>
      <td className="py-2 tabular-nums">{krw(m.cpaKrw)}</td>
    </tr>
  );
}

/** A/B variant table; dashes mark metrics with no denominator yet. */
export function AbResults({ rows }: { rows: VariantResult[] }) {
  if (rows.length === 0) return <Muted>{t("gr.ab.empty")}</Muted>;
  const head = ["gr.ab.variant", "gr.ab.impressions", "gr.ab.clicks", "gr.ab.ctr", "gr.ab.cvr", "gr.ab.cpa"];
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[32rem] text-sm">
        <caption className="sr-only">{t("gr.ab.caption")}</caption>
        <thead>
          <tr className="text-white/70">
            {head.map((k) => <th key={k} scope="col" className="py-2 text-start font-medium">{t(k)}</th>)}
          </tr>
        </thead>
        <tbody>{variantMetrics(rows).map((m) => <Row key={m.variant} m={m} />)}</tbody>
      </table>
    </div>
  );
}
