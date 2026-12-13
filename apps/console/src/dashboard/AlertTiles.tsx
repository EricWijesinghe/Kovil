import { Link } from "@tanstack/react-router";
import type { AdminDashboard } from "../api/types";
import { t } from "../i18n/useT";
import { Panel } from "../ui/primitives";
import { alertTileSpecs, type TileTone, type Visible } from "./alertTileSpecs";

const TONE: Record<TileTone, string> = { plain: "text-ink", pink: "text-[#E5226F]", amber: "text-[#B54708]" };

/** Prototype a-dash .kgrid: one card per open-work KPI. Each card links to its list; a card shows only when its widget is visible. */
export function AlertTiles({ kpis, visible }: { kpis: AdminDashboard["kpis"]; visible: Visible }) {
  return (
    <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-3 xl:grid-cols-6">
      {alertTileSpecs(kpis, visible).map((tile) => (
        <Link key={tile.id} to={tile.to} className="block">
          <Panel className="flex h-full flex-col p-4 hover:border-ink">
            <span className="text-[13px] text-dim">{t(tile.labelKey)}</span>
            <b className={`mt-1 block text-[28px] leading-[1.2] font-bold tabular-nums ${TONE[tile.tone]}`}>{tile.count.toLocaleString()}</b>
            {tile.sub ? <small className="mt-1 text-xs text-faint">{t(tile.sub.key, tile.sub.params)}</small> : null}
          </Panel>
        </Link>
      ))}
    </div>
  );
}
