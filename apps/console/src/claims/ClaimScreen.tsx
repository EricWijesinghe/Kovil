import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "@tanstack/react-router";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createChatEscalationApi } from "../chat/chatEscalationApi";
import { ChatHistory } from "../chat/ChatHistory";
import { formatKrw } from "../i18n/format";
import { LOCALE, t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Failed, Loading, PageTitle, Panel } from "../ui/primitives";
import { createClaimApi } from "./claimApi";
import { DiscretionaryRequest } from "./DiscretionaryRequest";

const client = createApiClient(env, navigator.language);
const claimApi = createClaimApi(client);
const chatApi = createChatEscalationApi(client);

/** A-16 claim mediation: original and translated history, questionnaire, and a discretionary refund request. */
export function ClaimScreen() {
  return <Gate min="STAFF" perm="admin:return:read">{() => <ClaimView />}</Gate>;
}

function ClaimView() {
  const { id = "" } = useParams({ strict: false });
  const claim = useQuery({ queryKey: ["claims", "one", id], queryFn: () => claimApi.claim(id), enabled: id !== "" });
  const history = useQuery({
    queryKey: ["claims", "history", claim.data?.orderId, LOCALE],
    queryFn: () => chatApi.orderMessages(claim.data?.orderId ?? "", LOCALE),
    enabled: claim.data !== undefined,
  });
  if (claim.isPending) return <Loading label={t("c.loading")} />;
  if (claim.isError) return <Failed message={errorMessage(claim.error)} retryLabel={t("c.retry")} onRetry={() => void claim.refetch()} />;
  const c = claim.data;
  return (
    <>
      <Link to="/chat/escalations" className="text-sm text-dim hover:text-ink">{t("chatDeadline.thread.back")}</Link>
      <PageTitle>{t("claim.title")}</PageTitle>
      <div className="mt-4 grid gap-4 lg:grid-cols-[minmax(0,2fr)_minmax(280px,1fr)]">
        <Panel className="flex flex-col gap-3">
          <h2 className="font-medium">{t("claim.history.title")}</h2>
          {history.isPending ? <Loading label={t("c.loading")} /> : null}
          {history.isError ? <Failed message={errorMessage(history.error)} retryLabel={t("c.retry")} onRetry={() => void history.refetch()} /> : null}
          {history.data ? <ChatHistory messages={history.data} /> : null}
        </Panel>
        <div className="flex flex-col gap-4">
          <Panel className="flex flex-col gap-2 text-sm">
            <h2 className="font-medium">{t("claim.questionnaire.title")}</h2>
            <Row label={t("claim.q.order")} value={c.orderId.slice(0, 8)} />
            <Row label={t("claim.q.kind")} value={t(`claim.kind.${c.kind}`)} />
            <Row label={t("claim.q.reason")} value={t(`claim.reason.${c.reasonCode}`)} />
            <Row label={t("claim.q.qty")} value={String(c.qty)} />
            <Row label={t("claim.q.refund")} value={c.refundAmountKrw === null ? t("claim.q.none") : formatKrw(c.refundAmountKrw)} />
            <Row label={t("claim.q.reject")} value={c.rejectReason ?? t("claim.q.none")} />
            <Row label={t("claim.q.help")} value={c.helpRequestedAt ? c.helpRequestedAt.slice(0, 16) : t("claim.q.none")} />
            <Row label={t("claim.q.due")} value={c.helpEscalationDueAt ? c.helpEscalationDueAt.slice(0, 16) : t("claim.q.none")} />
            <Badge label={t(`claim.status.${c.status}`)} />
          </Panel>
          <DiscretionaryRequest api={claimApi} returnId={c.id} />
        </div>
      </div>
    </>
  );
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <p className="flex justify-between gap-3">
      <span className="text-dim">{label}</span>
      <span className="text-right tabular-nums">{value}</span>
    </p>
  );
}
