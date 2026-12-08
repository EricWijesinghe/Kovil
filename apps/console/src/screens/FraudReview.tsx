import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createFraudApi, REVIEW_STATUSES, type ReviewDecision, type ReviewStatus } from "../api/fraud";
import { canDecide, riskBand } from "../fraud/fraudRules";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Failed, Loading, PageTitle, Panel, EmptyState } from "../ui/primitives";

const fraudApi = createFraudApi(createApiClient(env, navigator.language));

export function FraudReviewScreen() {
  return <Gate min="STAFF">{() => <FraudReviewView />}</Gate>;
}

function FraudReviewView() {
  const [status, setStatus] = useState<ReviewStatus>("OPEN");
  const queue = useQuery({ queryKey: ["fraud-reviews", status], queryFn: () => fraudApi.reviews(status) });

  return (
    <>
      <PageTitle>{t("fraud.title")}</PageTitle>
      <label className="mb-4 flex flex-col text-sm">
        {t("fraud.filterStatus")}
        <select aria-label={t("fraud.filterStatus")} value={status} onChange={(e) => setStatus(e.target.value as ReviewStatus)} className="rounded bg-black/[0.05] p-2">
          {REVIEW_STATUSES.map((s) => <option key={s} value={s}>{t(`fraud.status.${s}`)}</option>)}
        </select>
      </label>
      {queue.isPending ? <Loading label={t("c.loading")} /> : null}
      {queue.isError ? <Failed message={errorMessage(queue.error)} retryLabel={t("c.retry")} onRetry={() => void queue.refetch()} /> : null}
      {queue.data?.length === 0 ? <EmptyState label={t("fraud.empty")} /> : null}
      <ul className="flex flex-col gap-2">
        {(queue.data ?? []).map((r) => (
          <li key={r.id}>
            <Panel className="flex flex-wrap items-center justify-between gap-3">
              <span className="text-sm tabular-nums">
                {r.orderId.slice(0, 8)} · {t("fraud.score", { score: r.riskScore })} · {t(`fraud.band.${riskBand(r.riskScore)}`)}
              </span>
              <span className="flex flex-wrap gap-2">
                <Badge label={t(`fraud.action.${r.action}`)} tone="urgency" />
                <Badge label={t(`fraud.status.${r.status}`)} />
              </span>
              {canDecide(r.status) ? <DecisionButtons id={r.id} /> : null}
            </Panel>
          </li>
        ))}
      </ul>
    </>
  );
}

function DecisionButtons({ id }: { id: string }) {
  const qc = useQueryClient();
  const decide = useMutation({
    mutationFn: (decision: ReviewDecision) => fraudApi.decide(id, decision),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["fraud-reviews"] }),
  });
  return (
    <span className="flex flex-col gap-1">
      <span className="flex gap-2">
        <button type="button" disabled={decide.isPending} onClick={() => decide.mutate("APPROVE")} className="rounded bg-black/[0.05] px-3 py-1 text-sm">
          {t("fraud.approve")}
        </button>
        <button type="button" disabled={decide.isPending} onClick={() => decide.mutate("BLOCK")} className="rounded bg-black/[0.05] px-3 py-1 text-sm">
          {t("fraud.block")}
        </button>
      </span>
      {decide.isError ? <Failed message={errorMessage(decide.error)} retryLabel={t("c.retry")} onRetry={() => decide.reset()} /> : null}
    </span>
  );
}
