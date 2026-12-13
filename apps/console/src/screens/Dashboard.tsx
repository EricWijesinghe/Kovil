import { TranslationCostTile } from "../benefits/TranslationCostTile";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, Failed, Loading, Panel, PageTitle } from "../ui/primitives";
import { LOCALE, t } from "../i18n/useT";
import { settingsApi } from "../settings/api/instance";
import { dashboardLayoutApi } from "../dashboard/layoutApi";
import { AnomalySummary } from "../dashboard/AnomalySummary";
import { resolveLayout, type WidgetSpec } from "../dashboard/widgetRegistry";
import { AlertTiles } from "../dashboard/AlertTiles";
import { CommerceCharts } from "../dashboard/CommerceCharts";
import { TrendChart } from "../dashboard/TrendChart";

export function DashboardScreen() {
  return <Gate min="STAFF">{() => <Dashboard />}</Gate>;
}

function Dashboard() {
  const qc = useQueryClient();
  const q = useQuery({ queryKey: ["dashboard"], queryFn: () => api.dashboard() });
  const caps = useQuery({ queryKey: ["settings", "caps"], queryFn: () => settingsApi.capabilities() });
  const layout = useQuery({ queryKey: ["dashboard", "layout"], queryFn: () => dashboardLayoutApi.get() });
  const [editing, setEditing] = useState<WidgetSpec[] | null>(null);
  const [saveError, setSaveError] = useState<string | null>(null);
  if (q.isPending || caps.isPending || layout.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const readable = new Set(Object.entries(caps.data ?? {}).filter(([, c]) => c.read).map(([key]) => key));
  const widgets = resolveLayout(layout.data, readable);
  const shown = editing ?? widgets;
  const visibleIds = new Set(widgets.map((w) => w.id));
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
      <p className="-mt-3 mb-4 text-[13px] text-dim">{t("dash.asOf", { time: asOfLabel(q.dataUpdatedAt) })}</p>
      <h2 className="mb-3 text-sm font-medium text-dim">{t("cn.kpiTitle")}</h2>
      <AlertTiles
        kpis={q.data.kpis}
        visible={{
          products: visibleIds.has("products.today"),
          chats: visibleIds.has("chats.overdue"),
          claims: visibleIds.has("claims.mediation"),
          invoices: visibleIds.has("tracking.anomalies"),
        }}
      />
      <div className="mt-4">
        <CommerceCharts commerce={q.data.commerce} />
      </div>
      <Panel className="mt-4 flex flex-col gap-3 p-5">
        <h2 className="text-sm font-medium text-dim">{t("dash.trend.title")}</h2>
        <TrendChart trend={q.data.trend} />
      </Panel>
      <div className="mt-4"><TranslationCostTile /></div>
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

/** Prototype .psub "12월 8일 (화) 15:40 기준": the time the figures were fetched. */
function asOfLabel(ms: number): string {
  return new Intl.DateTimeFormat(LOCALE === "ko" ? "ko-KR" : "en-US", {
    month: "numeric",
    day: "numeric",
    weekday: "short",
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(ms));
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
        return void navigate({ to: "/products/today" });
      case "tracking.anomalies":
        return void navigate({ to: "/orders" });
      case "chats.overdue":
        return void navigate({ to: "/chat/escalations" });
      case "claims.mediation":
        return void navigate({ to: "/chat/escalations" });
      default:
        return void navigate({ to: "/settings/$group", params: { group: "app" } });
    }
  };
  return (
    <li>
      <Panel className="flex flex-col gap-3 p-4">
        <span className="text-[15px] font-semibold text-ink">{t(widget.titleKey)}</span>
        {widget.id === "tracking.anomalies" && !editing ? <AnomalySummary /> : null}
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
