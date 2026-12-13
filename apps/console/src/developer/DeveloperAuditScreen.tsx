import { useInfiniteQuery } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, EmptyState, Failed, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { LOCALE, t } from "../i18n/useT";

/** Audit actions written by developer-level changes (keys, critical settings, flags, branding). */
export const DEV_AUDIT_ACTIONS = [
  "integration.field.initialized",
  "integration.tested",
  "setting.critical.change_requested",
  "setting.critical.applied",
  "settings.update",
  "feature_flag.updated",
] as const;

type DevAction = (typeof DEV_AUDIT_ACTIONS)[number];

const CHIP = "rounded-full border px-3 py-1.5 text-sm font-medium";
const CHIP_ON = `${CHIP} border-ink bg-ink text-white`;
const CHIP_OFF = `${CHIP} border-[#dddddd] bg-white text-ink hover:bg-black/[0.03]`;

const formatAt = (iso: string): string => {
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? iso : d.toLocaleString(LOCALE);
};

/** Entry for `/developer/audit`: developer change history, one action at a time (append-only log). */
export function DeveloperAuditScreen() {
  return <Gate min="DEVELOPER">{() => <DeveloperAudit />}</Gate>;
}

function DeveloperAudit() {
  const [action, setAction] = useState<DevAction>(DEV_AUDIT_ACTIONS[0]);
  const filter = { actor: "", action, from: "", to: "" };
  const q = useInfiniteQuery({
    queryKey: ["audit", "developer", action],
    queryFn: ({ pageParam }) => api.audit(filter, pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
  });
  const items = q.data?.pages.flatMap((p) => p.items) ?? [];
  return (
    <>
      <PageTitle>{t("dev.audit.title")}</PageTitle>
      <Muted>{t("dev.audit.hint")}</Muted>
      <div role="group" aria-label={t("dev.audit.filter")} className="my-4 flex flex-wrap gap-2">
        {DEV_AUDIT_ACTIONS.map((a) => (
          <button key={a} type="button" aria-pressed={a === action} className={a === action ? CHIP_ON : CHIP_OFF} onClick={() => setAction(a)}>
            {t(`dev.audit.action.${a}`)}
          </button>
        ))}
      </div>
      {q.isPending ? <Loading label={t("c.loading")} /> : q.isError ? (
        <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />
      ) : items.length === 0 ? <EmptyState label={t("dev.audit.empty")} /> : (
        <div className="flex flex-col gap-2">
          {items.map((a) => (
            <Panel key={a.id} className="p-4">
              <p className="font-medium">
                {t(`dev.audit.action.${action}`)} <span className="font-mono text-sm text-dim">{a.targetId ?? a.targetType}</span>
              </p>
              <p className="text-xs text-dim">{formatAt(a.occurredAt)} · {a.actorId ?? t("dev.audit.system")}</p>
            </Panel>
          ))}
          {q.hasNextPage ? (
            <Button variant="ghost" disabled={q.isFetchingNextPage} onClick={() => void q.fetchNextPage()}>{t("cn.more")}</Button>
          ) : null}
        </div>
      )}
    </>
  );
}
