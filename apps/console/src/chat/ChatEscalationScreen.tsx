import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { LOCALE, t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Loading, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";
import { createChatEscalationApi, type ChatEscalation, type EscalatedMessage } from "./chatEscalationApi";
import { ADMIN_REPLY_MAX, adminReplyProblem, byOldestBreach, hoursSinceDelay } from "./chatEscalationRules";

const chatEscalationApi = createChatEscalationApi(createApiClient(env, navigator.language));
const ESCALATION_PERMISSION = "chat:escalation:read";
const REFRESH_MS = 60_000;

export function ChatEscalationScreen() {
  return <Gate min="STAFF" perm={ESCALATION_PERMISSION}>{() => <ChatEscalationList />}</Gate>;
}

function ChatEscalationList() {
  const [openThread, setOpenThread] = useState<string | null>(null);
  const queue = useQuery({
    queryKey: ["chat", "escalations"],
    queryFn: () => chatEscalationApi.list(),
    refetchInterval: REFRESH_MS,
  });
  const rows = byOldestBreach(queue.data ?? []);

  return (
    <>
      <PageTitle>{t("chatDeadline.title")}</PageTitle>
      <Muted>{t("chatDeadline.subtitle")}</Muted>
      {queue.isPending ? <Loading label={t("c.loading")} /> : null}
      {queue.isError ? <Failed message={errorMessage(queue.error)} retryLabel={t("c.retry")} onRetry={() => void queue.refetch()} /> : null}
      {queue.data?.length === 0 ? <Muted>{t("chatDeadline.empty")}</Muted> : null}
      <ul className="mt-4 flex flex-col gap-2">
        {rows.map((row) => (
          <li key={row.threadId}>
            <EscalationRow row={row} nowMs={queue.dataUpdatedAt} onOpen={() => setOpenThread(row.threadId)} />
          </li>
        ))}
      </ul>
      {openThread ? <EscalatedThread threadId={openThread} /> : null}
    </>
  );
}

function EscalationRow({ row, nowMs, onOpen }: { row: ChatEscalation; nowMs: number; onOpen: () => void }) {
  return (
    <Panel className="flex flex-wrap items-center justify-between gap-2">
      <span className="flex flex-col gap-0.5 text-sm">
        <span className="flex items-center gap-2">
          <Badge label={t("chatDeadline.badge")} tone="danger" />
          <span className="font-medium">{t("chatDeadline.threadRef", { id: row.threadId.slice(0, 8) })}</span>
        </span>
        <span className="text-dim">{t("chatDeadline.parties", { buyerId: row.buyerId, sellerId: row.sellerId })}</span>
      </span>
      <span className="flex flex-col items-end gap-0.5 text-xs text-dim">
        <span>{t("chatDeadline.waiting", { hours: hoursSinceDelay(row.delayedAt, nowMs) })}</span>
        <span>{t("chatDeadline.delayedAt", { time: formatTime(row.delayedAt) })}</span>
        <Button variant="ghost" onClick={onOpen}>{t("chatDeadline.open")}</Button>
      </span>
    </Panel>
  );
}

/** Admin join (C-34): the raw thread, and a reply that shows as the black Kovil bubble. */
function EscalatedThread({ threadId }: { threadId: string }) {
  const queryClient = useQueryClient();
  const [draft, setDraft] = useState("");
  const [error, setError] = useState<string | null>(null);
  const messagesKey = ["chat", "escalations", threadId, "messages"];
  const messages = useQuery({
    queryKey: messagesKey,
    queryFn: () => chatEscalationApi.messages(threadId),
    refetchInterval: REFRESH_MS,
  });
  const reply = useMutation({
    mutationFn: (body: string) => chatEscalationApi.reply(threadId, body),
    onSuccess: () => {
      setDraft("");
      setError(null);
      void queryClient.invalidateQueries({ queryKey: messagesKey });
    },
    onError: (err) => setError(errorMessage(err)),
  });
  const send = () => {
    const problem = adminReplyProblem(draft);
    if (problem) {
      setError(t(problem));
      return;
    }
    reply.mutate(draft.trim());
  };

  return (
    <Panel className="mt-4 flex flex-col gap-3">
      <span className="font-medium">{t("chatDeadline.thread.title", { id: threadId.slice(0, 8) })}</span>
      {messages.isPending ? <Loading label={t("c.loading")} /> : null}
      {messages.isError ? <Failed message={errorMessage(messages.error)} retryLabel={t("c.retry")} onRetry={() => void messages.refetch()} /> : null}
      <ul className="flex flex-col gap-2">
        {(messages.data ?? []).map((m) => (
          <ThreadMessage key={m.id} message={m} />
        ))}
      </ul>
      <TextArea label={t("chatDeadline.reply.label")} value={draft} maxLength={ADMIN_REPLY_MAX} onChange={(e) => setDraft(e.target.value)} />
      {error ? <Muted>{error}</Muted> : null}
      <div>
        <Button onClick={send} disabled={reply.isPending}>{t("chatDeadline.reply.send")}</Button>
      </div>
    </Panel>
  );
}

function ThreadMessage({ message }: { message: EscalatedMessage }) {
  return (
    <li className={message.fromAdmin ? "flex flex-col gap-1 rounded-md bg-action p-2 text-white" : "flex flex-col gap-1 rounded-md border p-2"}>
      <span className="text-xs opacity-80">
        {message.fromAdmin ? t("chatDeadline.thread.kovil") : t("chatDeadline.thread.party", { senderId: message.senderId })} · {formatTime(message.createdAt)}
      </span>
      <span className="whitespace-pre-wrap text-sm">{message.body}</span>
    </li>
  );
}

const formatTime = (iso: string): string =>
  new Intl.DateTimeFormat(LOCALE, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
