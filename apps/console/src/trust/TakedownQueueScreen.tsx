import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createTrustApi, TAKEDOWN_STATUSES, type TakedownStatus, type TakedownView } from "../api/trust";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { takedownActions, type TakedownAction } from "./trustRules";

const trustApi = createTrustApi(createApiClient(env, navigator.language));

/** Takedown notices: STAFF reads the queue, ADMIN decides (server enforces trust:takedown:*). */
export function TakedownQueueScreen() {
  return <Gate min="STAFF">{() => <TakedownQueueView />}</Gate>;
}

function TakedownQueueView() {
  const [status, setStatus] = useState<TakedownStatus>("RECEIVED");
  const queue = useQuery({ queryKey: ["takedown-queue", status], queryFn: () => trustApi.takedowns(status) });

  return (
    <>
      <PageTitle>{t("trust.takedowns.title")}</PageTitle>
      <label className="mb-4 flex flex-col text-sm">
        {t("trust.filterStatus")}
        <select aria-label={t("trust.filterStatus")} value={status} onChange={(e) => setStatus(e.target.value as TakedownStatus)} className="rounded bg-black/[0.05] p-2">
          {TAKEDOWN_STATUSES.map((s) => <option key={s} value={s}>{t(`trust.takedownStatus.${s}`)}</option>)}
        </select>
      </label>
      {queue.isPending ? <Loading label={t("c.loading")} /> : null}
      {queue.isError ? <Failed message={errorMessage(queue.error)} retryLabel={t("c.retry")} onRetry={() => void queue.refetch()} /> : null}
      {queue.data?.length === 0 ? <Muted>{t("trust.takedowns.empty")}</Muted> : null}
      <ul className="flex flex-col gap-2">
        {(queue.data ?? []).map((n) => (
          <li key={n.id}>
            <TakedownRow notice={n} />
          </li>
        ))}
      </ul>
    </>
  );
}

const ACTION_PATH: Record<TakedownAction, (id: string) => Promise<TakedownView>> = {
  reject: (id) => trustApi.rejectTakedown(id),
  remove: (id) => trustApi.removeTakedown(id),
  restore: (id) => trustApi.restoreTakedown(id),
};

function TakedownRow({ notice }: { notice: TakedownView }) {
  const qc = useQueryClient();
  const actions = takedownActions(notice.status);
  const act = useMutation({
    mutationFn: (action: TakedownAction) => ACTION_PATH[action](notice.id),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["takedown-queue"] }),
  });

  return (
    <Panel className="flex flex-col gap-2">
      <div className="flex flex-wrap items-center justify-between gap-2 text-sm">
        <span className="tabular-nums">{notice.id.slice(0, 8)} · {t("trust.takedowns.listing", { id: notice.listingId.slice(0, 8) })}</span>
        <Badge label={t(`trust.takedownStatus.${notice.status}`)} />
      </div>
      {actions.length > 0 ? (
        <Gate min="ADMIN">
          {() => (
            <div className="flex flex-wrap gap-2">
              {actions.map((a) => (
                <Button key={a} variant={a === "restore" ? "ghost" : "danger"} disabled={act.isPending} onClick={() => act.mutate(a)}>
                  {t(`trust.takedowns.action.${a}`)}
                </Button>
              ))}
            </div>
          )}
        </Gate>
      ) : null}
      {act.isError ? <Failed message={errorMessage(act.error)} retryLabel={t("c.retry")} onRetry={() => act.reset()} /> : null}
    </Panel>
  );
}
