import { useQuery } from "@tanstack/react-query";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Failed, Loading, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";

export function DashboardScreen() {
  return <Gate min="STAFF">{() => <Dashboard />}</Gate>;
}

function Dashboard() {
  const q = useQuery({ queryKey: ["kpis"], queryFn: () => api.kpis() });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const tiles = [
    { label: t("o.pendingProducts"), value: q.data.pendingProducts },
    { label: t("o.liveProducts"), value: q.data.liveProducts },
    { label: t("o.pendingSellers"), value: q.data.pendingSellers },
    { label: t("o.totalUsers"), value: q.data.activeUsers },
  ];
  return (
    <>
      <PageTitle>{t("o.dashboard")}</PageTitle>
      <h2 className="mb-3 text-sm font-medium text-white/[0.74]">{t("cn.kpiTitle")}</h2>
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {tiles.map((tile) => (
          <Panel key={tile.label} className="flex flex-col gap-4 p-5">
            <p className="text-sm font-medium text-white/[0.74]">{tile.label}</p>
            <p className="text-4xl font-semibold tabular-nums tracking-tight">{tile.value.toLocaleString()}</p>
          </Panel>
        ))}
      </div>
    </>
  );
}
