import { useInfiniteQuery } from "@tanstack/react-query";
import { useState, type ChangeEvent } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, Failed, Field, Loading, Muted, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";

type Filter = { actor: string; action: string; from: string; to: string };
const EMPTY_FILTER: Filter = { actor: "", action: "", from: "", to: "" };

export function AuditScreen() {
  return <Gate min="ADMIN">{() => <Audit />}</Gate>;
}

function Audit() {
  const [draft, setDraft] = useState<Filter>(EMPTY_FILTER);
  const [applied, setApplied] = useState<Filter>(EMPTY_FILTER);
  const q = useInfiniteQuery({
    queryKey: ["audit", applied],
    queryFn: ({ pageParam }) => api.audit(applied, pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
  });
  const set = (key: keyof Filter) => (e: ChangeEvent<HTMLInputElement>) => setDraft({ ...draft, [key]: e.target.value });
  return (
    <>
      <PageTitle>{t("o.audit")}</PageTitle>
      <Muted>{t("cn.auditAppendOnly")}</Muted>
      <form className="my-4 grid gap-3 md:grid-cols-4" onSubmit={(e) => { e.preventDefault(); setApplied(draft); }}>
        <Field label={t("cn.auditActor")} value={draft.actor} onChange={set("actor")} />
        <Field label={t("cn.auditAction")} value={draft.action} onChange={set("action")} />
        <Field label={t("cn.auditFrom")} type="date" value={draft.from} onChange={set("from")} />
        <Field label={t("cn.auditTo")} type="date" value={draft.to} onChange={set("to")} />
        <div className="md:col-span-4">
          <Button type="submit">{t("cn.auditFilter")}</Button>
        </div>
      </form>
      {q.isPending ? <Loading label={t("c.loading")} /> : q.isError ? (
        <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />
      ) : (
        <div className="flex flex-col gap-2">
          {q.data.pages.flatMap((p) => p.items).map((a) => (
            <Panel key={a.id} className="p-4">
              <p className="font-medium">{a.action} <span className="text-white/[0.74]">{a.targetType}{a.targetId ? `:${a.targetId}` : ""}</span></p>
              <p className="text-xs text-white/[0.74]">
                {a.occurredAt.slice(0, 19).replace("T", " ")} · {a.actorId ?? "system"}
              </p>
            </Panel>
          ))}
          {q.hasNextPage ? <Button variant="ghost" disabled={q.isFetchingNextPage} onClick={() => void q.fetchNextPage()}>{t("cn.more")}</Button> : null}
        </div>
      )}
    </>
  );
}
