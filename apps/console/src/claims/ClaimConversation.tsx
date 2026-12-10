import type { UseQueryResult } from "@tanstack/react-query";
import { useState } from "react";
import { errorMessage } from "../api/errors";
import type { ChatMessage } from "../chat/chatEscalationApi";
import { t } from "../i18n/useT";
import { Failed, Loading, Muted, Panel } from "../ui/primitives";
import type { ReturnClaim } from "./claimApi";

interface ConversationProps {
  claim: UseQueryResult<ReturnClaim, Error>;
  history: UseQueryResult<ChatMessage[], Error>;
}

/** Center pane (A-16): order conversation, translated text first, original text under it when the toggle is on. */
export function ClaimConversation({ claim, history }: ConversationProps) {
  const [showOriginal, setShowOriginal] = useState(false);
  if (claim.isPending && claim.fetchStatus !== "idle") return <Loading label={t("c.loading")} />;
  if (claim.isError) return <Failed message={errorMessage(claim.error)} retryLabel={t("c.retry")} onRetry={() => void claim.refetch()} />;
  if (!claim.data) return <Muted>{t("claim.pickOne")}</Muted>;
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
      <Compose />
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
        <li key={m.id} className="flex flex-col gap-0.5 rounded-md border border-hairline p-3 text-sm">
          <span className="text-xs text-dim">
            {t("claim.history.sender", { id: m.senderId })} · {m.createdAt.slice(0, 16)}
          </span>
          <p className="whitespace-pre-wrap">{m.body}</p>
          {showOriginal && m.originalBody ? <small className="whitespace-pre-wrap text-dim">{m.originalBody}</small> : null}
        </li>
      ))}
    </ul>
  );
}

/** Admin reply needs an endpoint that does not exist yet (gap-analysis A2-24). Rendered disabled, not faked. */
function Compose() {
  return (
    <div className="flex flex-col gap-2 border-t border-hairline pt-3">
      <textarea
        disabled
        rows={2}
        aria-label={t("claim.conv.compose")}
        placeholder={t("claim.conv.compose")}
        className="w-full rounded-md border border-[#cccccc] p-2 text-sm disabled:bg-black/[0.03]"
      />
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs text-dim">{t("claim.conv.notConnected")}</span>
        <button type="button" disabled className="inline-flex items-center rounded-md bg-action px-2.5 py-1 text-sm text-white disabled:opacity-50">
          {t("claim.conv.send")}
        </button>
      </div>
    </div>
  );
}
