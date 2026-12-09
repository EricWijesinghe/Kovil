import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "@tanstack/react-router";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { LOCALE, t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Failed, Loading, Muted, PageTitle } from "../ui/primitives";
import { ChatHistory } from "./ChatHistory";
import { createChatEscalationApi } from "./chatEscalationApi";

const chatEscalationApi = createChatEscalationApi(createApiClient(env, navigator.language));

/** Join view (A-15): read-only transcript of an overdue thread, original text one toggle away. */
export function ChatThreadScreen() {
  return <Gate min="STAFF" perm="chat:escalation:read">{() => <ChatThreadView />}</Gate>;
}

function ChatThreadView() {
  const { threadId = "" } = useParams({ strict: false });
  const q = useQuery({
    queryKey: ["chat", "thread", threadId, LOCALE],
    queryFn: () => chatEscalationApi.threadMessages(threadId, LOCALE),
    enabled: threadId !== "",
  });
  return (
    <>
      <Link to="/chat/escalations" className="text-sm text-dim hover:text-ink">{t("chatDeadline.thread.back")}</Link>
      <PageTitle>{t("chatDeadline.thread.title", { id: threadId.slice(0, 8) })}</PageTitle>
      <Muted>{t("chatDeadline.thread.staffNote")}</Muted>
      <div className="mt-4">
        {q.isPending ? <Loading label={t("c.loading")} /> : null}
        {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
        {q.data ? <ChatHistory messages={q.data} /> : null}
      </div>
    </>
  );
}
