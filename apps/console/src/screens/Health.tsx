import { useQuery } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { client } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { HEALTH_CHECKS, dynamicCheckGroup } from "../health/checks";

type CheckStatus = "OK" | "FAILED" | "UNMEASURED";
interface CheckRow {
  id: string;
  status: CheckStatus;
  detail: string | null;
}

const TONE: Record<CheckStatus, "success" | "danger" | "neutral"> = { OK: "success", FAILED: "danger", UNMEASURED: "neutral" };

export function HealthScreen() {
  return <Gate min="ADMIN">{() => <Health />}</Gate>;
}

function Health() {
  const navigate = useNavigate();
  const q = useQuery({
    queryKey: ["system", "health"],
    queryFn: () => client.get<CheckRow[]>("/v1/admin/system/health"),
    refetchInterval: 60_000,
  });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const byId = new Map(q.data.map((row) => [row.id, row]));
  const known = new Set<string>(HEALTH_CHECKS.map((c) => c.id));
  const dynamic = q.data.filter((row) => !known.has(row.id) && dynamicCheckGroup(row.id) !== null);
  const onControl = (key: string) => void navigate({ to: "/settings", search: { key } });
  return (
    <>
      <PageTitle>{t("health.title")}</PageTitle>
      <Muted>{t("health.hint")}</Muted>
      <ul className="mt-4 flex flex-col gap-3">
        {HEALTH_CHECKS.map((check) => (
          <HealthRow key={check.id} label={t(check.labelKey)} row={byId.get(check.id)} controlKey={check.controlKey} onControl={onControl} />
        ))}
        {dynamic.map((row) => {
          const group = dynamicCheckGroup(row.id);
          const label = group ? `${t(group.labelKey)}: ${group.name}` : row.id;
          return <HealthRow key={row.id} label={label} row={row} controlKey={null} onControl={onControl} />;
        })}
      </ul>
    </>
  );
}

function HealthRow({ label, row, controlKey, onControl }: { label: string; row: CheckRow | undefined; controlKey: string | null; onControl: (key: string) => void }) {
  const status: CheckStatus = row?.status ?? "UNMEASURED";
  return (
    <li>
      <Panel className="flex flex-wrap items-center justify-between gap-3 p-4">
        <div className="flex flex-col gap-1">
          <span className="text-[15px] font-semibold text-ink">{label}</span>
          {row?.detail ? <span className="text-sm text-dim">{row.detail}</span> : null}
        </div>
        <div className="flex items-center gap-3">
          <Badge label={t(`health.status.${status}`)} tone={TONE[status]} />
          {controlKey ? (
            <Button variant="ghost" onClick={() => onControl(controlKey)}>
              {t("health.control")}
            </Button>
          ) : (
            <span className="text-sm text-dim">{t("health.infra")}</span>
          )}
        </div>
      </Panel>
    </li>
  );
}
