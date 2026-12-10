import { useQuery } from "@tanstack/react-query";
import { createAdminApi } from "../api/admin";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { useSession } from "../auth/useSession";
import { t } from "../i18n/useT";
import { canRevealPii } from "../trust/trustRules";
import { reasonOf } from "./revealRules";
import { Failed, Loading, Muted } from "../ui/primitives";

const adminApi = createAdminApi(createApiClient(env, navigator.language));

/** Who revealed this member's contacts, when, and why. Read from the audit log (audit:read). */
export function RevealLog({ userId }: { userId: string }) {
  const me = useSession();
  const allowed = me !== undefined && me !== null && canRevealPii(me.role);
  const log = useQuery({
    queryKey: ["pii-reveal-log", userId],
    queryFn: () => adminApi.audit({ action: "PII_REVEAL" }),
    enabled: allowed,
  });
  if (!allowed) return null;
  if (log.isPending) return <Loading label={t("c.loading")} />;
  if (log.isError) return <Failed message={errorMessage(log.error)} retryLabel={t("c.retry")} onRetry={() => void log.refetch()} />;
  const rows = log.data.items.filter((e) => e.targetId === userId);
  if (rows.length === 0) return <Muted>{t("lookup.revealLogEmpty")}</Muted>;
  return (
    <section className="flex flex-col gap-2">
      <h3 className="text-sm font-semibold">{t("lookup.revealLog")}</h3>
      <ul className="flex flex-col gap-1 text-sm">
        {rows.map((e) => (
          <li key={e.id} className="flex flex-wrap justify-between gap-2 tabular-nums">
            <span>{e.occurredAt.slice(0, 16).replace("T", " ")}</span>
            <span className="text-dim">{e.actorId ? e.actorId.slice(0, 8) : "—"}</span>
            <span>{reasonOf(e.after)}</span>
          </li>
        ))}
      </ul>
    </section>
  );
}
