import { useState } from "react";
import type { UseQueryResult } from "@tanstack/react-query";
import type { ChatMessage, ChatThread } from "../../chatApi";
import { formatDeadline } from "../../claimRules";
import { useT } from "../../i18n";
import type { SellerReturn } from "../../returnsApi";
import type { SellerSession } from "../../session";
import { StatusDot } from "../../ui/StatusDot";
import { ClaimSummary } from "./ClaimSummary";
import { Composer } from "./Composer";

/** Prototype `.cv`: header, message list (claim summary card in claim modes), composer. */
export function Conversation({
  session,
  thread,
  threadId,
  messages,
  claim,
  showClaim,
}: {
  readonly session: SellerSession;
  readonly thread: ChatThread | undefined;
  readonly threadId: string | undefined;
  readonly messages: UseQueryResult<readonly ChatMessage[]>;
  readonly claim: SellerReturn | undefined;
  readonly showClaim: boolean;
}) {
  const { t } = useT();
  const [showOriginal, setShowOriginal] = useState(false);

  if (threadId === undefined || thread === undefined) {
    return <section className="flex items-center justify-center text-sm text-dim">{t("chat.selectThread")}</section>;
  }

  return (
    <section className="flex min-w-0 flex-col">
      <header className="flex items-center gap-2.5 border-b border-[#eee] px-4 py-3">
        <b className="text-[15px]">{thread.counterpartName}</b>
        {thread.delayedAt !== null && <StatusDot tone="amber">{t("chat.delayed")}</StatusDot>}
        <label className="ml-auto flex items-center gap-1.5 text-xs text-[#666]">
          <input type="checkbox" checked={showOriginal} onChange={(e) => setShowOriginal(e.target.checked)} />
          {t("chat.showOriginal")}
        </label>
      </header>
      <div className="flex min-h-0 flex-1 flex-col gap-2.5 overflow-y-auto p-4">
        {showClaim && claim !== undefined && <ClaimSummary claim={claim} />}
        {claim?.helpRequestedAt && (
          <p className="self-center rounded bg-[#f4f4f5] px-3 py-1.5 text-xs text-[#555]">
            {t("chat.helpRequested", { at: formatDeadline(claim.helpRequestedAt) })}
          </p>
        )}
        {messages.isPending && <p className="text-sm text-dim">{t("chat.loading")}</p>}
        {messages.isError && (
          <p role="alert" className="text-sm text-red-600">
            {t("chat.messagesError")}
          </p>
        )}
        {messages.isSuccess && messages.data.length === 0 && <p className="text-sm text-dim">{t("chat.noMessagesYet")}</p>}
        {(messages.data ?? []).map((m) => (
          <Bubble key={m.id} message={m} mine={String(m.senderId) === session.me.id} showOriginal={showOriginal} />
        ))}
      </div>
      <Composer session={session} threadId={threadId} />
    </section>
  );
}

function Bubble({ message, mine, showOriginal }: { readonly message: ChatMessage; readonly mine: boolean; readonly showOriginal: boolean }) {
  const { t } = useT();
  const text = showOriginal && message.originalBody !== null ? message.originalBody : message.body;
  return (
    <div className={`flex max-w-[70%] flex-col ${mine ? "self-end items-end" : "self-start items-start"}`}>
      <p className={`m-0 rounded-xl px-3 py-2 text-sm whitespace-pre-wrap ${mine ? "bg-ink text-white" : "border border-rule bg-canvas"}`}>{text}</p>
      <small className="mt-1 text-xs text-[#999]">
        {message.originalBody !== null && !showOriginal ? t("chat.translated") : ""} {formatDeadline(message.createdAt)}
      </small>
    </div>
  );
}
