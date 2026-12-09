import { useQuery } from "@tanstack/react-query";
import { createAdminApi } from "../api/admin";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { t } from "../i18n/useT";
import { Failed, Loading, Muted, Panel } from "../ui/primitives";
import { memberNumber, revealReasonOf } from "./revealRules";

const adminApi = createAdminApi(createApiClient(env, navigator.language));

/** Every PII_REVEAL audit row: who looked, at which member, when and why (A-22 access log). */
export function RevealLog() {
  const log = useQuery({ queryKey: ["pii-reveal-log"], queryFn: () => adminApi.audit({ action: "PII_REVEAL" }) });
  return (
    <Panel className="mt-6 flex flex-col gap-3">
      <h2 className="font-semibold">{t("lookup.logTitle")}</h2>
      {log.isPending ? <Loading label={t("c.loading")} /> : null}
      {log.isError ? <Failed message={errorMessage(log.error)} retryLabel={t("c.retry")} onRetry={() => void log.refetch()} /> : null}
      {log.data?.items.length === 0 ? <Muted>{t("lookup.logEmpty")}</Muted> : null}
      {log.data && log.data.items.length > 0 ? (
        <table className="w-full text-sm">
          <thead className="text-start text-dim">
            <tr>
              <th className="text-start font-medium">{t("lookup.logWhen")}</th>
              <th className="text-start font-medium">{t("lookup.logAdmin")}</th>
              <th className="text-start font-medium">{t("lookup.logMember")}</th>
              <th className="text-start font-medium">{t("lookup.logReason")}</th>
            </tr>
          </thead>
          <tbody>
            {log.data.items.map((e) => (
              <tr key={e.id} className="border-t border-black/5">
                <td className="tabular-nums">{new Date(e.occurredAt).toLocaleString()}</td>
                <td className="tabular-nums">{e.actorId ? e.actorId.slice(0, 8) : "—"}</td>
                <td className="tabular-nums">{e.targetId ? memberNumber(e.targetId) : "—"}</td>
                <td>{revealReasonOf(e.after)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
    </Panel>
  );
}
