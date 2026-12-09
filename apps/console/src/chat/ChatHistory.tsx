import { useState } from "react";
import type { ChatMessage } from "./chatEscalationApi";
import { t } from "../i18n/useT";
import { Muted } from "../ui/primitives";

/** Staff chat transcript. Shows the translation by default; the toggle switches to the original text. */
export function ChatHistory({ messages }: { messages: readonly ChatMessage[] }) {
  const [showOriginal, setShowOriginal] = useState(false);
  return (
    <div className="flex flex-col gap-3">
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" checked={showOriginal} onChange={(e) => setShowOriginal(e.target.checked)} />
        {t("claim.history.showOriginal")}
      </label>
      {messages.length === 0 ? <Muted>{t("claim.history.empty")}</Muted> : null}
      <ul className="flex flex-col gap-2">
        {messages.map((m) => (
          <li key={m.id} className="rounded-md border border-line p-3 text-sm">
            <span className="block text-xs text-dim">
              {t("claim.history.sender", { id: m.senderId })} · {m.createdAt.slice(0, 16)}
            </span>
            <p className="whitespace-pre-wrap">{showOriginal ? (m.originalBody ?? m.body) : m.body}</p>
          </li>
        ))}
      </ul>
    </div>
  );
}
