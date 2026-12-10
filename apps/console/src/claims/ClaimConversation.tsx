import { useMutation, useQueryClient, type UseQueryResult } from "@tanstack/react-query";
import { useState } from "react";
import { type ChatEscalationApi, type ChatMessage } from "../chat/chatEscalationApi";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Button, Failed, Loading, Muted, Panel } from "../ui/primitives";
import type { ReturnClaim } from "./claimApi";

interface ConversationProps {
  claim: UseQueryResult<ReturnClaim, Error>;
  history: UseQueryResult<ChatMessage[], Error>;
  chatApi: ChatEscalationApi;
}

/** Center pane (A-16): order conversation, translated text first, original text under it when the toggle is on. */
export function ClaimConversation({ claim, history, chatApi }: ConversationProps) {
  const [showOriginal, setShowOriginal] = useState(false);
  if (claim.isPending && claim.fetchStatus !== "idle") return <Loading label={t("c.loading")} />;
  if (claim.isError) return <Failed message={errorMessage(claim.error)} retryLabel={t("c.retry")} onRetry={() => void claim.refetch()} />;
  if (!claim.data) return <Muted>{t("claim.pickOne")}</Muted>;
  // Replies go to the thread of the newest message on the order (history is oldest first).
  const threadId = history.data?.at(-1)?.threadId ?? null;
  return (
    <Panel className="flex min-h-[360px] flex-col gap-3">
      <header className="flex flex-wrap items-center justify-between gap-2 border-b border-hairline pb-3">
        <h2 className="font-semibold">{t("claim.conv.header", { orderId: claim.data.orderId.slice(0, 8) })}</h2>
        <label className="flex items-center gap-2 text-sm text-dim">
          <input type="checkbox" role="switch" checked={showOriginal} onChange={(e) => setShowOriginal(e.target.checked)} />
          {t("claim.history.showOriginal")}
        </label>
      </header>
      <Transcript history={history} showOriginal={showOriginal} />
      <Compose chatApi={chatApi} threadId={threadId} />
    </Panel>
  );
}

function Transcript({ history, showOriginal }: { history: UseQueryResult<ChatMessage[], Error>; showOriginal: boolean }) {
  if (history.isPending) return <Loading label={t("c.loading")} />;
  if (history.isError) return <Failed message={errorMessage(history.error)} retryLabel={t("c.retry")} onRetry={() => void history.refetch()} />;
  const messages = history.data ?? [];
  if (messages.length === 0) return <Muted>{t("claim.history.empty")}</Muted>;
  return (
    <ul className="flex flex-1 flex-col gap-3">
      {messages.map((m) => (
        <li
          key={m.id}
          className={`flex flex-col gap-0.5 rounded-md border p-3 text-sm ${m.fromAdmin ? "border-black bg-black text-white" : "border-hairline"}`}
        >
          <span className={`text-xs ${m.fromAdmin ? "text-white/70" : "text-dim"}`}>
            {m.fromAdmin ? t("claim.conv.staffLabel") : t("claim.history.sender", { id: m.senderId })} · {m.createdAt.slice(0, 16)}
          </span>
          <p className="whitespace-pre-wrap">{m.body}</p>
          {showOriginal && m.originalBody ? (
            <small className={`whitespace-pre-wrap ${m.fromAdmin ? "text-white/70" : "text-dim"}`}>{m.originalBody}</small>
          ) : null}
        </li>
      ))}
    </ul>
  );
}

/** Admin reply through the audited escalation route. Disabled when the order has no chat thread. */
function Compose({ chatApi, threadId }: { chatApi: ChatEscalationApi; threadId: string | null }) {
  const [text, setText] = useState("");
  const queryClient = useQueryClient();
  const send = useMutation({
    mutationFn: (body: string) => chatApi.replyAsStaff(threadId ?? "", body),
    onSuccess: () => {
      setText("");
      void queryClient.invalidateQueries({ queryKey: ["claims", "history"] });
    },
  });
  const body = text.trim();
  const canSend = threadId !== null && body !== "" && !send.isPending;
  return (
    <div className="flex flex-col gap-2 border-t border-hairline pt-3">
      <textarea
        value={text}
        onChange={(e) => setText(e.target.value)}
        disabled={threadId === null}
        rows={2}
        aria-label={t("claim.conv.compose")}
        placeholder={t("claim.conv.compose")}
        className="w-full rounded-md border border-[#cccccc] p-2 text-sm disabled:bg-black/[0.03]"
      />
      <div className="flex items-center justify-between gap-2">
        <span role={send.isError ? "alert" : undefined} className={`text-xs ${send.isError ? "text-danger" : "text-dim"}`}>
          {send.isError ? errorMessage(send.error) : threadId === null ? t("claim.conv.noThread") : ""}
        </span>
        <Button type="button" disabled={!canSend} onClick={() => send.mutate(body)}>
          {t("claim.conv.send")}
        </Button>
      </div>
    </div>
  );
}
