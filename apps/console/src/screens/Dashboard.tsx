import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, Failed, Loading, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";
import { settingsApi } from "../settings/api/instance";
import { dashboardLayoutApi } from "../dashboard/layoutApi";
import { resolveLayout, type WidgetSpec } from "../dashboard/widgetRegistry";
import { exceptionTiles, headlineTiles, type KpiTile } from "../dashboard/kpiTiles";
import { formatKrw } from "../i18n/format";

export function DashboardScreen() {
  return <Gate min="STAFF">{() => <Dashboard />}</Gate>;
}

function Dashboard() {
  const qc = useQueryClient();
  const q = useQuery({ queryKey: ["kpis"], queryFn: () => api.kpis() });
  const caps = useQuery({ queryKey: ["settings", "caps"], queryFn: () => settingsApi.capabilities() });
  const layout = useQuery({ queryKey: ["dashboard", "layout"], queryFn: () => dashboardLayoutApi.get() });
  const [editing, setEditing] = useState<WidgetSpec[] | null>(null);
  const [saveError, setSaveError] = useState<string | null>(null);
  if (q.isPending || caps.isPending || layout.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const readable = new Set(Object.entries(caps.data ?? {}).filter(([, c]) => c.read).map(([key]) => key));
  const widgets = resolveLayout(layout.data, readable);
  const shown = editing ?? widgets;
  const exceptions = exceptionTiles(q.data);
  const headline = headlineTiles(q.data);
  const save = async () => {
    setSaveError(null);
    try {
      await dashboardLayoutApi.save(shown.map((w) => w.id));
      setEditing(null);
      await qc.invalidateQueries({ queryKey: ["dashboard", "layout"] });
    } catch (e) {
      setSaveError(errorMessage(e));
    }
  };
  return (
    <>
      <PageTitle>{t("o.dashboard")}</PageTitle>
      <h2 className="mb-3 text-sm font-medium text-dim">{t("cn.kpiTitle")}</h2>
      <ul className="mb-6 grid gap-3 md:grid-cols-2" aria-label={t("o.exceptions")}>
        {exceptions.map((tile) => (
          <li key={tile.id}>
            <ExceptionCard tile={tile} />
          </li>
        ))}
      </ul>
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {headline.map((tile) => (
          <KpiTileLink key={tile.id} tile={tile} />
        ))}
      </div>
      <div className="mb-3 mt-8 flex items-center justify-between gap-3">
        <h2 className="text-sm font-medium text-dim">{t("dash.widgetsTitle")}</h2>
        {editing ? (
          <div className="flex gap-2">
            <Button variant="ghost" onClick={() => setEditing(null)}>{t("dash.cancel")}</Button>
            <Button onClick={() => void save()}>{t("dash.save")}</Button>
          </div>
        ) : (
          <Button variant="ghost" onClick={() => setEditing(widgets)}>{t("dash.customize")}</Button>
        )}
      </div>
      {saveError ? <p role="alert" className="mb-2 text-sm text-danger">{saveError}</p> : null}
      <ul className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
        {shown.map((w, index) => (
          <WidgetCard
            key={w.id}
            widget={w}
            editing={editing !== null}
            canUp={index > 0}
            canDown={index < shown.length - 1}
            onMove={(delta) => setEditing(move(shown, index, delta))}
          />
        ))}
      </ul>
    </>
  );
}

function tileValue(tile: KpiTile): string {
  return tile.format === "krw" ? formatKrw(tile.value) : tile.value.toLocaleString();
}

function toneClass(tone: KpiTile["tone"]): string {
  if (tone === "success") return "text-success";
  if (tone === "trust") return "text-trust-text";
  return "";
}

/** Headline number that opens the list behind it. */
function KpiTileLink({ tile }: { tile: KpiTile }) {
  return (
    <Link to={tile.to} className="block glass-transition rounded-lg focus-visible:outline focus-visible:outline-2">
      <Panel className="flex flex-col gap-4 p-5">
        <p className="min-h-10 text-balance text-sm font-medium text-dim">{t(tile.labelKey)}</p>
        <p className={`text-4xl font-semibold tabular-nums tracking-tight ${toneClass(tile.tone)}`}>{tileValue(tile)}</p>
      </Panel>
    </Link>
  );
}

/** Exception card: waiting work with a button into its list. */
function ExceptionCard({ tile }: { tile: KpiTile }) {
  return (
    <Panel className="flex flex-wrap items-center justify-between gap-3 p-4">
      <span className="text-sm font-medium text-dim">
        {t(tile.labelKey)}: <span className={`text-2xl font-semibold tabular-nums ${toneClass(tile.tone)}`}>{tileValue(tile)}</span>
      </span>
      <Link to={tile.to} className="text-sm font-medium text-ink underline-offset-2 hover:underline">{t("dash.open")}</Link>
    </Panel>
  );
}

function WidgetCard({
  widget,
  editing,
  canUp,
  canDown,
  onMove,
}: {
  widget: WidgetSpec;
  editing: boolean;
  canUp: boolean;
  canDown: boolean;
  onMove: (delta: -1 | 1) => void;
}) {
  const navigate = useNavigate();
  const open = () => {
    switch (widget.id) {
      case "orders.today":
        return void navigate({ to: "/orders" });
      case "payouts.due":
        return void navigate({ to: "/payouts" });
      case "fraud.queue":
        return void navigate({ to: "/fraud" });
      case "system.health":
        return void navigate({ to: "/health" });
      case "ai.budget":
        return void navigate({ to: "/settings/$group", params: { group: "ai" } });
      case "products.today":
        return void navigate({ to: "/review" });
      case "tracking.anomalies":
        return void navigate({ to: "/orders" });
      case "chats.overdue":
        return void navigate({ to: "/chat/escalations" });
      case "claims.mediation":
        return void navigate({ to: "/support" });
      default:
        return void navigate({ to: "/settings/$group", params: { group: "app" } });
    }
  };
  return (
    <li>
      <Panel className="flex flex-col gap-3 p-4">
        <span className="text-[15px] font-semibold text-ink">{t(widget.titleKey)}</span>
        {editing ? (
          <div className="flex gap-2">
            <Button variant="ghost" disabled={!canUp} onClick={() => onMove(-1)} aria-label={`${t("dash.moveUp")} ${t(widget.titleKey)}`}>↑</Button>
            <Button variant="ghost" disabled={!canDown} onClick={() => onMove(1)} aria-label={`${t("dash.moveDown")} ${t(widget.titleKey)}`}>↓</Button>
          </div>
        ) : (
          <Button variant="ghost" onClick={open}>{t("dash.open")}</Button>
        )}
      </Panel>
    </li>
  );
}

function move(list: readonly WidgetSpec[], index: number, delta: -1 | 1): WidgetSpec[] {
  const next = [...list];
  const target = index + delta;
  const current = next[index];
  const other = next[target];
  if (!current || !other) return next;
  next[index] = other;
  next[target] = current;
  return next;
}
